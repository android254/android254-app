package ke.kotlinke.android254.core.domain.people

private const val OWN_PHOTOS_PATH = "/storage/v1/object/public/avatars/"

fun Member.hasOwnPhoto(): Boolean = avatarUrl?.contains(OWN_PHOTOS_PATH) == true
