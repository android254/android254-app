package ke.kotlinke.android254.core.local.secure

import kotlinx.cinterop.CFTypeRefVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSData
import platform.Foundation.NSMutableDictionary
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/**
 * A [SecureStorage] backed by the iOS Keychain. Each key is one generic-password item, with the key as its account
 * and [SERVICE] as its service. Items use `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`, so they are readable
 * after the first unlock and never leave the device in a backup.
 *
 * Unverified: this code has not been built or run on iOS, since Xcode is uninstalled on this machine. It follows the
 * standard SecItemAdd, SecItemCopyMatching and SecItemDelete pattern from the sibling registration app.
 */
@OptIn(ExperimentalForeignApi::class)
class KeychainSecureStorage : SecureStorage {
    private companion object {
        /** The Keychain service name that groups this app's items. */
        const val SERVICE = "ke.kotlinke.android254.secure"
    }

    private fun query(key: String): NSMutableDictionary =
        NSMutableDictionary().apply {
            setObject(kSecClassGenericPassword, forKey = kSecClass)
            setObject(SERVICE, forKey = kSecAttrService)
            setObject(key, forKey = kSecAttrAccount)
        }

    override suspend fun get(key: String): String? {
        val searchQuery =
            query(key).apply {
                setObject(true, forKey = kSecReturnData)
                setObject(kSecMatchLimitOne, forKey = kSecMatchLimit)
            }

        return memScoped {
            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(searchQuery, result.ptr)
            if (status != errSecSuccess) {
                return@memScoped null
            }

            val data = result.value as? NSData ?: return@memScoped null
            NSString.create(data, NSUTF8StringEncoding) as String?
        }
    }

    override suspend fun put(
        key: String,
        value: String,
    ) {
        val data =
            (value as NSString).dataUsingEncoding(NSUTF8StringEncoding)
                ?: error("Failed to encode value for Keychain storage")

        SecItemDelete(query(key))

        val addQuery =
            query(key).apply {
                setObject(data, forKey = kSecValueData)
                setObject(kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly, forKey = kSecAttrAccessible)
            }
        val status = SecItemAdd(addQuery, null)
        check(status == errSecSuccess) { "Keychain save failed with status $status" }
    }

    override suspend fun remove(key: String) {
        SecItemDelete(query(key))
    }
}
