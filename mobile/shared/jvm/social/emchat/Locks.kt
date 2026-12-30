package social.emchat

import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.interfaces.ECPrivateKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** The system's own encryption on Android and on computers. The iPhone has its own version with the same name. */
object Locks {
    private val random = SecureRandom()

    fun random(size: Int) = ByteArray(size).also(random::nextBytes)

    /** AES-256-GCM. Opening throws when the key is wrong or anything was changed. */
    fun lock(key: ByteArray, iv: ByteArray, data: ByteArray, context: ByteArray?) = aes(Cipher.ENCRYPT_MODE, key, iv, data, context)
    fun open(key: ByteArray, iv: ByteArray, data: ByteArray, context: ByteArray?) = aes(Cipher.DECRYPT_MODE, key, iv, data, context)

    private fun aes(mode: Int, key: ByteArray, iv: ByteArray, data: ByteArray, context: ByteArray?): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        if (context != null) cipher.updateAAD(context)
        return cipher.doFinal(data)
    }

    fun hmac(key: ByteArray, data: ByteArray): ByteArray = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(key, "HmacSHA256")); doFinal(data) }

    fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)

    /** Elliptic-curve Diffie-Hellman on P-256: [mine] as PKCS#8, [theirs] as SPKI. */
    fun agree(mine: ByteArray, theirs: ByteArray): ByteArray {
        val keys = KeyFactory.getInstance("EC")
        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(keys.generatePrivate(PKCS8EncodedKeySpec(mine)))
        agreement.doPhase(keys.generatePublic(X509EncodedKeySpec(theirs)), true)
        return agreement.generateSecret()
    }

    /** A new P-256 pair: the public half as SPKI, the secret number as 32 bytes. */
    fun newPair(): Pair<ByteArray, ByteArray> {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec("secp256r1"), random)
        val pair = generator.generateKeyPair()
        return pair.public.encoded to bytes32((pair.private as ECPrivateKey).s)
    }

    private fun bytes32(number: BigInteger) = number.toByteArray().let { if (it.size > 32) it.copyOfRange(it.size - 32, it.size) else ByteArray(32 - it.size) + it }

    /** PBKDF2 with HMAC-SHA-256. The same PIN typed on different keyboards gives the same key. */
    fun stretch(pin: String, salt: ByteArray, rounds: Int): ByteArray {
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
}