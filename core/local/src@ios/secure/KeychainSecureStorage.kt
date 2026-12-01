package ke.kotlinke.android254.core.local.secure

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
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
 */
@OptIn(ExperimentalForeignApi::class)
class KeychainSecureStorage : SecureStorage {
    private companion object {
        const val SERVICE = "ke.kotlinke.android254.secure"
    }

    override suspend fun get(key: String): String? =
        withQuery(key, kSecReturnData to kCFBooleanTrue, kSecMatchLimit to kSecMatchLimitOne) { query ->
            memScoped {
                val result = alloc<CFTypeRefVar>()
                if (SecItemCopyMatching(query, result.ptr) != errSecSuccess) {
                    return@memScoped null
                }
                val data = CFBridgingRelease(result.value) as? NSData ?: return@memScoped null
                NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
            }
        }

    override suspend fun put(
        key: String,
        value: String,
    ) {
        val data =
            NSString.create(string = value).dataUsingEncoding(NSUTF8StringEncoding)
                ?: error("Failed to encode value for Keychain storage")
        withQuery(key) { SecItemDelete(it) }

        val dataRef = CFBridgingRetain(data)
        try {
            withQuery(
                key,
                kSecValueData to dataRef,
                kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
            ) { query ->
                val status = SecItemAdd(query, null)
                check(status == errSecSuccess) { "Keychain save failed with status $status" }
            }
        } finally {
            CFRelease(dataRef)
        }
    }

    override suspend fun remove(key: String) {
        withQuery(key) { SecItemDelete(it) }
    }

    // The dictionary retains what it holds, so the bridged strings and the dictionary are released afterwards.
    private fun <T> withQuery(
        key: String,
        vararg extras: Pair<CFStringRef?, CFTypeRef?>,
        block: (CFMutableDictionaryRef?) -> T,
    ): T {
        val service = CFBridgingRetain(SERVICE)
        val account = CFBridgingRetain(key)
        val query =
            CFDictionaryCreateMutable(
                kCFAllocatorDefault,
                0,
                kCFTypeDictionaryKeyCallBacks.ptr,
                kCFTypeDictionaryValueCallBacks.ptr,
            )
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, service)
            CFDictionaryAddValue(query, kSecAttrAccount, account)
            extras.forEach { (name, value) -> CFDictionaryAddValue(query, name, value) }
            return block(query)
        } finally {
            CFRelease(query)
            CFRelease(service)
            CFRelease(account)
        }
    }
}
