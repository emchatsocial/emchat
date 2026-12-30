import CryptoKit
import Foundation
import Shared

/// Apple's own encryption, for the parts that only Swift can reach. Used by Locks.kt.
final class CryptoLocks: AppleLocks {
    private static let tag = 16

    func seal(key: Data, iv: Data, data: Data, context: Data) -> Data? {
        guard let nonce = try? AES.GCM.Nonce(data: iv),
              let box = try? AES.GCM.seal(data, using: SymmetricKey(data: key), nonce: nonce, authenticating: context) else { return nil }
        return box.ciphertext + box.tag
    }

    func open(key: Data, iv: Data, data: Data, context: Data) -> Data? {
        guard data.count >= Self.tag, let nonce = try? AES.GCM.Nonce(data: iv),
              let box = try? AES.GCM.SealedBox(nonce: nonce, ciphertext: data.dropLast(Self.tag), tag: data.suffix(Self.tag)) else { return nil }
        return try? AES.GCM.open(box, using: SymmetricKey(data: key), authenticating: context)
    }

    func agree(mine: Data, theirs: Data) -> Data? {
        guard let mine = try? P256.KeyAgreement.PrivateKey(derRepresentation: mine),
              let theirs = try? P256.KeyAgreement.PublicKey(derRepresentation: theirs),
              let secret = try? mine.sharedSecretFromKeyAgreement(with: theirs) else { return nil }
        return secret.withUnsafeBytes { Data($0) }
    }

    func pair() -> [Data] {
        let new = P256.KeyAgreement.PrivateKey()
        return [new.publicKey.derRepresentation, new.rawRepresentation]
    }
}
