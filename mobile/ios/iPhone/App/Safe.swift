import Foundation
import Security
import Shared

/// Keeps the sign-in and the chat keys in the iPhone's keychain. They never leave this iPhone: not in a backup, not through iCloud.
final class Keychain: Safe {
    private let service = "social.emchat"

    init() {
        // The keychain outlives a deleted app. Whoever installs EMChat again starts from the beginning.
        if !UserDefaults.standard.bool(forKey: "installed") {
            SecItemDelete([kSecClass: kSecClassGenericPassword, kSecAttrService: service] as CFDictionary)
            UserDefaults.standard.set(true, forKey: "installed")
        }
    }

    private func item(_ name: String) -> [CFString: Any] {
        [kSecClass: kSecClassGenericPassword, kSecAttrService: service, kSecAttrAccount: name]
    }

    func load(name: String) -> Data? {
        var query = item(name)
        query[kSecReturnData] = true
        var found: CFTypeRef?
        return SecItemCopyMatching(query as CFDictionary, &found) == errSecSuccess ? found as? Data : nil
    }

    func save(name: String, data: Data?) {
        guard let data else { SecItemDelete(item(name) as CFDictionary); return }
        let new: [CFString: Any] = [kSecValueData: data, kSecAttrAccessible: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly]
        if SecItemUpdate(item(name) as CFDictionary, new as CFDictionary) == errSecItemNotFound {
            SecItemAdd(item(name).merging(new) { $1 } as CFDictionary, nil)
        }
    }
}
