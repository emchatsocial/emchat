package social.emchat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.interfaces.ECPrivateKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.text.Normalizer
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** The building blocks, byte for byte the same as the website's assets/js/e2e.js. */
object Seal {
    private val random = SecureRandom()

    fun random(size: Int) = ByteArray(size).also(random::nextBytes)
    fun b64(data: ByteArray): String = Base64.getEncoder().encodeToString(data)
    fun unb64(text: String): ByteArray = Base64.getDecoder().decode(text)
    fun b64u(data: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(data)
    fun unb64u(text: String): ByteArray = Base64.getUrlDecoder().decode(text)

    fun lock(key: ByteArray, iv: ByteArray, data: ByteArray, context: ByteArray? = null) = aes(Cipher.ENCRYPT_MODE, key, iv, data, context)
    fun open(key: ByteArray, iv: ByteArray, data: ByteArray, context: ByteArray? = null) = aes(Cipher.DECRYPT_MODE, key, iv, data, context)

    private fun aes(mode: Int, key: ByteArray, iv: ByteArray, data: ByteArray, context: ByteArray?): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        if (context != null) cipher.updateAAD(context)
        return cipher.doFinal(data)
    }

    private fun hmac(key: ByteArray, vararg data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        data.forEach(mac::update)
        return mac.doFinal()
    }

    /** The key two people share: their key pair agreement, tied to one chat and one pair of keys. */
    fun shared(mine: PrivateKey, theirs: String, salt: String, info: String): ByteArray {
        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(mine)
        agreement.doPhase(KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(unb64(theirs))), true)
        return hmac(hmac(salt.toByteArray(), agreement.generateSecret()), info.toByteArray(), byteArrayOf(1))
    }

    class Pair(val public: String, val private: String)

    fun newPair(): Pair {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec("secp256r1"), random)
        val pair = generator.generateKeyPair()
        val spki = pair.public.encoded
        return Pair(b64(spki), b64(pkcs8((pair.private as ECPrivateKey).s, spki)))
    }

    /** Written the way browsers write it (with the public half inside), so every browser can read it back. */
    private fun pkcs8(secret: BigInteger, spki: ByteArray): ByteArray {
        val number = secret.toByteArray().let { if (it.size > 32) it.copyOfRange(it.size - 32, it.size) else ByteArray(32 - it.size) + it }
        return hex("308187020100301306072a8648ce3d020106082a8648ce3d030107046d306b0201010420") + number + hex("a144034200") + spki.copyOfRange(26, 91)
    }

    private fun hex(text: String) = ByteArray(text.length / 2) { text.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    fun privateKey(pkcs8: String): PrivateKey = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(unb64(pkcs8)))

    /** Slow on purpose, so a stolen backup can't be opened by trying PINs quickly. */
    fun pinKey(pin: String, salt: ByteArray, rounds: Int): ByteArray {
        val clean = Normalizer.normalize(pin, Normalizer.Form.NFKC)
        if (clean.all { it.code in 1..126 }) {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(clean.toCharArray(), salt, rounds, 256)).encoded
        }
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(clean.toByteArray(), "HmacSHA256"))
        var block = mac.doFinal(salt + byteArrayOf(0, 0, 0, 1))
        val out = block.copyOf()
        repeat(rounds - 1) {
            block = mac.doFinal(block)
            for (i in out.indices) out[i] = (out[i].toInt() xor block[i].toInt()).toByte()
        }
        return out
    }

    /** Six short groups of numbers that identify a public key. */
    fun fingerprint(public: String): String {
        val hash = MessageDigest.getInstance("SHA-256").digest(unb64(public))
        return (0 until 12 step 2).joinToString(" ") {
            ((((hash[it].toInt() and 255) shl 8) or (hash[it + 1].toInt() and 255)) % 100000).toString().padStart(5, '0')
        }
    }
}

@Serializable
data class SealedFile(val k: String = "", val iv: String = "", val n: String = "", val m: String = "", val s: Long = 0, val w: Int = 0, val h: Int = 0)

@Serializable
data class Payload(val v: Int = 2, val t: String = "", val a: List<SealedFile> = emptyList())

@Serializable
private data class Envelope(val s: Long, val w: Map<String, String>, val iv: String, val ct: String)

@Serializable
private data class Ring(val v: Int = 1, val keys: Map<String, String> = emptyMap())

/** Why a message can't be read on this device. */
enum class Unreadable { LOCKED, LOST, NOT_FOR_YOU, DAMAGED }

class SealException(val why: Unreadable) : Exception(why.name)

/** This member's keys on this device, and everything that is locked or opened with them. */
class Vault(private val api: Api, private val device: Device, private val uid: Long) {
    enum class State { OFFLINE, NONE, READY, LOCKED }

    private val file = "keys-$uid"
    private val lock = Mutex()
    private var mine: Map<String, String> = emptyMap()        // public key -> private key
    private var current: PublicKeyInfo? = null                // the key others use to write to this member
    private var myIds: Set<Long> = emptySet()
    private val known = HashMap<Long, PublicKeyInfo>()
    private val agreed = HashMap<String, ByteArray>()
    private var loaded = false

    var hasBackup = false
        private set

    val state: State
        get() = when {
            !loaded -> State.OFFLINE
            current == null -> State.NONE
            current!!.public_key in mine -> State.READY
            else -> State.LOCKED
        }

    val publicKey get() = current?.public_key.orEmpty()

    /** Reads the keys on this device and asks the server which one is in use. The first time ever, makes one. */
    suspend fun start() = lock.withLock {
        withContext(Dispatchers.Default) {
            if (mine.isEmpty()) device.load(file)?.let { mine = json.decodeFromString<Ring>(it.decodeToString()).keys }
        }
        refresh()
        if (state == State.NONE) makeKey()
    }

    private suspend fun refresh() {
        val answer = api.get<Answer>("/e2e/state")
        current = answer.key?.copy(user_id = uid)
        myIds = answer.my_keys.toSet()
        hasBackup = answer.has_backup
        current?.let { known[it.id] = it }
        loaded = true
    }

    private suspend fun makeKey() {
        val pair = withContext(Dispatchers.Default) { Seal.newPair() }
        // Kept on the device before the server hears about it, so a key can never be in use without its other half.
        remember(mapOf(pair.public to pair.private))
        api.post<Answer>("/e2e/setup", "public_key" to pair.public)
        refresh()
    }

    private suspend fun remember(keys: Map<String, String>) = withContext(Dispatchers.IO) {
        mine = mine + keys
        agreed.clear()
        device.save(file, json.encodeToString(Ring(keys = mine)).toByteArray())
    }

    /** Earlier messages stay unreadable here; new ones work right away. */
    suspend fun startFresh() = lock.withLock { makeKey() }

    suspend fun restore(pin: String) = lock.withLock {
        val list = json.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(LockedBackup.serializer()), api.get<Answer>("/e2e/backup").backups ?: JsonArray(emptyList()))
        val found = withContext(Dispatchers.Default) {
            list.mapNotNull { backup ->
                runCatching {
                    val (iv, locked) = backup.keyring.split(":")
                    val key = Seal.pinKey(pin, Seal.unb64u(backup.salt), backup.iterations)
                    json.decodeFromString<Ring>(Seal.open(key, Seal.unb64u(iv), Seal.unb64u(locked)).decodeToString()).keys
                }.getOrNull()
            }
        }
        if (found.isEmpty()) throw ApiError(T("That PIN doesn't match any of your backups."), 422)
        remember(found.reduce { a, b -> a + b })
        refresh()
    }

    /** [replace] removes older backups, so an old PIN stops working. */
    suspend fun backUp(pin: String, replace: Boolean) = lock.withLock {
        if (state != State.READY) throw SealException(Unreadable.LOCKED)
        val salt = Seal.random(16)
        val iv = Seal.random(12)
        val ring = withContext(Dispatchers.Default) {
            Seal.b64u(iv) + ":" + Seal.b64u(Seal.lock(Seal.pinKey(pin, salt, ROUNDS), iv, json.encodeToString(Ring.serializer(), Ring(1, mine)).toByteArray()))
        }
        api.post<Answer>("/e2e/backup", "keyring" to ring, "salt" to Seal.b64u(salt), "iterations" to ROUNDS, "replace" to if (replace) 1 else 0)
        hasBackup = true
    }

    /** True when [pin] opens at least one backup. */
    suspend fun checkPin(pin: String): Boolean = runCatching { restore(pin) }.fold({ true }, { if (it is ApiError && it.status != 422) throw it else false })

    suspend fun removeBackups() {
        api.post<Answer>("/e2e/backup/delete")
        hasBackup = false
    }

    // ---------------------------------------------------------------- writing

    /** Everyone's key in this chat, or null when someone has none yet and the message can't be encrypted. */
    suspend fun recipients(chat: Long): Pair<List<PublicKeyInfo>?, List<String>> {
        val members = api.get<Answer>("/e2e/members/$chat").members
        val missing = members.filter { it.user_id != uid && it.key == null }.map { it.username }
        val keys = members.mapNotNull { m -> m.key?.copy(user_id = m.user_id) }
        synchronized(known) { keys.forEach { known[it.id] = it } }
        return (if (missing.isEmpty()) keys else null) to missing
    }

    suspend fun lock(chat: Long, payload: Payload, recipients: List<PublicKeyInfo>): String = withContext(Dispatchers.Default) {
        val me = current ?: throw SealException(Unreadable.LOCKED)
        if (me.public_key !in mine) throw SealException(Unreadable.LOCKED)
        val messageKey = Seal.random(32)
        val iv = Seal.random(12)
        val text = Seal.lock(messageKey, iv, json.encodeToString(FullPayload.serializer(), FullPayload(payload)).toByteArray(), context(chat, uid, me.id))
        val wrapped = LinkedHashMap<String, String>()
        (recipients + me).distinctBy { it.id }.forEach { to ->
            val wrapIv = Seal.random(12)
            wrapped[to.id.toString()] = Seal.b64u(wrapIv) + "." + Seal.b64u(Seal.lock(agreement(chat, me.id, to.id, me.public_key, to.public_key), wrapIv, messageKey))
        }
        "e2e2:" + Seal.b64u(json.encodeToString(Envelope.serializer(), Envelope(me.id, wrapped, Seal.b64u(iv), Seal.b64u(text))).toByteArray())
    }

    fun lockFile(name: String, mime: String, bytes: ByteArray, w: Int, h: Int): Pair<SealedFile, ByteArray> {
        val key = Seal.random(32)
        val iv = Seal.random(12)
        return SealedFile(Seal.b64u(key), Seal.b64u(iv), name, mime, bytes.size.toLong(), w, h) to Seal.lock(key, iv, bytes)
    }

    fun openFile(info: SealedFile, bytes: ByteArray): ByteArray = Seal.open(Seal.unb64u(info.k), Seal.unb64u(info.iv), bytes)

    // ---------------------------------------------------------------- reading

    fun isLocked(body: String) = body.startsWith("e2e1:") || body.startsWith("e2e2:")

    /** Looks up every key these messages need in one go. */
    suspend fun prepare(bodies: List<String>) {
        val ids = bodies.filter(::isLocked).flatMap(::keysIn).toSet() - synchronized(known) { known.keys.toSet() }
        ids.chunked(100).forEach { part ->
            val found = api.get<Answer>("/e2e/keys", "ids" to part.joinToString(",")).keys
            synchronized(known) { found.forEach { (id, key) -> known[id.toLong()] = key.copy(id = id.toLong()) } }
        }
    }

    private fun envelope(body: String) = runCatching { json.decodeFromString<Envelope>(Seal.unb64u(body.substring(5)).decodeToString()) }.getOrNull()

    private fun keysIn(body: String): List<Long> {
        ORIGINAL.matchEntire(body)?.let { return listOf(it.groupValues[1].toLong(), it.groupValues[2].toLong()) }
        val e = envelope(body) ?: return emptyList()
        return listOf(e.s) + e.w.keys.mapNotNull { it.toLongOrNull() }.filter { it in myIds }
    }

    suspend fun open(chat: Long, sender: Long, body: String): Payload = withContext(Dispatchers.Default) {
        try {
            ORIGINAL.matchEntire(body)?.let { return@withContext openOriginal(chat, sender, it) }
            val e = envelope(body) ?: throw SealException(Unreadable.DAMAGED)
            val from = key(e.s)
            if (from == null || from.user_id != sender) throw SealException(Unreadable.DAMAGED)
            val forMe = e.w.keys.mapNotNull { it.toLongOrNull() }.filter { it in myIds }
            if (forMe.isEmpty()) throw SealException(Unreadable.NOT_FOR_YOU)
            val id = forMe.firstOrNull { key(it)?.public_key in mine } ?: throw SealException(if (state == State.LOCKED) Unreadable.LOCKED else Unreadable.LOST)
            val (iv, locked) = e.w.getValue(id.toString()).split(".")
            val messageKey = Seal.open(agreement(chat, e.s, id, key(id)!!.public_key, from.public_key), Seal.unb64u(iv), Seal.unb64u(locked))
            json.decodeFromString<Payload>(Seal.open(messageKey, Seal.unb64u(e.iv), Seal.unb64u(e.ct), context(chat, sender, e.s)).decodeToString())
        } catch (e: SealException) {
            throw e
        } catch (e: Exception) {
            throw SealException(Unreadable.DAMAGED)
        }
    }

    /** The first message format, only ever read. */
    private fun openOriginal(chat: Long, sender: Long, m: MatchResult): Payload {
        val s = m.groupValues[1].toLong()
        val r = m.groupValues[2].toLong()
        val from = key(s)
        if (from == null || from.user_id != sender) throw SealException(Unreadable.DAMAGED)
        val my = key(if (sender == uid) s else r)
        val their = key(if (sender == uid) r else s)
        if (my == null || their == null || my.user_id != uid) throw SealException(Unreadable.DAMAGED)
        val private = mine[my.public_key] ?: throw SealException(if (state == State.LOCKED) Unreadable.LOCKED else Unreadable.LOST)
        val key = Seal.shared(Seal.privateKey(private), their.public_key, "emchat-e2e-v1:$chat", "${minOf(s, r)}:${maxOf(s, r)}")
        return Payload(1, Seal.open(key, Seal.unb64u(m.groupValues[3]), Seal.unb64u(m.groupValues[4]), "emchat:$chat:$sender:$s:$r".toByteArray()).decodeToString())
    }

    private fun key(id: Long) = synchronized(known) { known[id] }

    private fun context(chat: Long, sender: Long, key: Long) = "emchat2:$chat:$sender:$key".toByteArray()

    private fun agreement(chat: Long, from: Long, to: Long, my: String, their: String): ByteArray {
        val name = "$chat:$from:$to"
        synchronized(agreed) { agreed[name] }?.let { return it }
        val private = mine[my] ?: throw SealException(Unreadable.LOST)
        val key = Seal.shared(Seal.privateKey(private), their, "emchat-e2e2:$chat", "$from:$to")
        synchronized(agreed) { agreed[name] = key }
        return key
    }

    private companion object {
        const val ROUNDS = 600_000
        val ORIGINAL = Regex("^e2e1:(\\d+):(\\d+):([A-Za-z0-9_-]{16}):([A-Za-z0-9_-]+)$")
    }
}

/** Same as [Payload], but every field is always written, also when it has its usual value. */
@Serializable
private class FullPayload(
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS) val v: Int = 2,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS) val t: String = "",
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS) val a: List<SealedFile> = emptyList(),
) {
    constructor(p: Payload) : this(2, p.t, p.a)
}
