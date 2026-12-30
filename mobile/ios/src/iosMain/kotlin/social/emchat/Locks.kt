package social.emchat

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.refTo
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CCHmac
import platform.CoreCrypto.CCKeyDerivationPBKDF
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.kCCHmacAlgSHA256
import platform.CoreCrypto.kCCPBKDF2
import platform.CoreCrypto.kCCPRFHmacAlgSHA256
import platform.CoreCrypto.kCCSuccess
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.precomposedStringWithCompatibilityMapping
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import platform.posix.memcpy

/** The part of Apple's encryption that only Swift can reach (CryptoKit). See iPhone/Locks.swift. null means it didn't work. */
interface AppleLocks {
    fun seal(key: NSData, iv: NSData, data: NSData, context: NSData): NSData?
    fun open(key: NSData, iv: NSData, data: NSData, context: NSData): NSData?
    fun agree(mine: NSData, theirs: NSData): NSData?

    /** The public half as SPKI, then the secret number as 32 bytes. */
    fun pair(): List<NSData>
}

/** The system's own encryption on the iPhone. */
@OptIn(ExperimentalForeignApi::class)
object Locks {
    lateinit var apple: AppleLocks

    fun random(size: Int) = ByteArray(size).also { out ->
        out.usePinned { check(SecRandomCopyBytes(kSecRandomDefault, size.convert(), it.addressOf(0)) == errSecSuccess) }
    }

    /** AES-256-GCM. Opening throws when the key is wrong or anything was changed. */
    fun lock(key: ByteArray, iv: ByteArray, data: ByteArray, context: ByteArray?): ByteArray =
        checkNotNull(apple.seal(key.data(), iv.data(), data.data(), (context ?: ByteArray(0)).data())).array()

    fun open(key: ByteArray, iv: ByteArray, data: ByteArray, context: ByteArray?): ByteArray =
        checkNotNull(apple.open(key.data(), iv.data(), data.data(), (context ?: ByteArray(0)).data())).array()

    fun hmac(key: ByteArray, data: ByteArray) = ByteArray(32).also { CCHmac(kCCHmacAlgSHA256, key.refTo(0), key.size.convert(), data.refTo(0), data.size.convert(), it.refTo(0)) }

    fun sha256(data: ByteArray): ByteArray = UByteArray(32).also { CC_SHA256(data.refTo(0), data.size.convert(), it.refTo(0)) }.asByteArray()

    /** Elliptic-curve Diffie-Hellman on P-256: [mine] as PKCS#8, [theirs] as SPKI. */
    fun agree(mine: ByteArray, theirs: ByteArray): ByteArray = checkNotNull(apple.agree(mine.data(), theirs.data())).array()

    /** A new P-256 pair: the public half as SPKI, the secret number as 32 bytes. */
    fun newPair(): Pair<ByteArray, ByteArray> = apple.pair().map { it.array() }.let { (public, secret) -> check(public.size == 91 && secret.size == 32); public to secret }

    /** PBKDF2 with HMAC-SHA-256. The same PIN typed on different keyboards gives the same key. */
    @Suppress("CAST_NEVER_SUCCEEDS")
    fun stretch(pin: String, salt: ByteArray, rounds: Int): ByteArray {
        val clean = (pin as NSString).precomposedStringWithCompatibilityMapping
        val out = UByteArray(32)
        val done = CCKeyDerivationPBKDF(
            kCCPBKDF2, clean, clean.encodeToByteArray().size.convert(), salt.asUByteArray().refTo(0), salt.size.convert(),
            kCCPRFHmacAlgSHA256, rounds.convert(), out.refTo(0), out.size.convert(),
        )
        check(done == kCCSuccess)
        return out.asByteArray()
    }
}

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
fun ByteArray.data(): NSData = if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.convert()) }

@OptIn(ExperimentalForeignApi::class)
fun NSData.array(): ByteArray = ByteArray(length.toInt()).also { out -> if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), bytes, length) } }