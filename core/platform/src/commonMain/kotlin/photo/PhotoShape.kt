package ke.kotlinke.android254.core.platform.photo

// Faces are usually nearer the top of a tall picture, so a profile photo keeps more of it.
enum class PhotoShape(
    internal val width: Int,
    internal val height: Int,
    internal val spaceAboveDivisor: Int,
) {
    Profile(width = 512, height = 512, spaceAboveDivisor = 3),
    Poster(width = 1200, height = 675, spaceAboveDivisor = 2),
}
