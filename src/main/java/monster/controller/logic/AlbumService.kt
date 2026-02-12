package monster.controller.logic

import grep.database.DBJPA
import monster.`object`.MyUser
import monster.config.CfgAlbum
import monster.dao.mapping.UserAlbumEntity
import monster.dao.mapping.main.ResAlbumImageEntity
import kotlin.random.Random

val sampleData = "0".repeat(64)

fun getDefaultImageData(albumId: Int, imgId: Int) =
    sampleData.substring(0, CfgAlbum.getImage(albumId, imgId).numberFragment)

fun getRandomFragment(albumId: Int, imgId: Int) = Random.nextInt(0, CfgAlbum.getImage(albumId, imgId).numberFragment)

fun isFinish(imgData: String) = "1".repeat(imgData.length).equals(imgData)

fun numberOpenFragment(imgData: String) = imgData.length - imgData.replace("1", "").length

//fun getNextCoverAlbum(resImage: ResAlbumImageEntity) = CfgAlbum.mKeyAlbum.get("${resImage.albumId + 1}_1")

fun getUnlockImage(mUser: MyUser): ArrayList<ResAlbumImageEntity> {
    val mImage = mUser.resources.mImage
    val unlockImages = arrayListOf<ResAlbumImageEntity>()
    for ((key, image) in mImage) {
        if (image.finish) {
            val albumId = key.split("_")[0];
            val imageId = key.split("_")[1];
            val resImage = CfgAlbum.getImage(albumId.toInt(), imageId.toInt())

            if (resImage.imageId == 1) { // cover
                val nextCoverImage = CfgAlbum.mKeyAlbum.get("${resImage.albumId + 1}_1")
                if (nextCoverImage != null && !mImage.containsKey(nextCoverImage.key()) && nextCoverImage.requiredLevel <= mUser.user.level) {
                    unlockImages.add(nextCoverImage)
                }
            }

            val nextImage = CfgAlbum.mKeyAlbum.get("${resImage.albumId}_${resImage.imageId + 1}")
            if (nextImage != null && !mImage.containsKey(nextImage.key()) && nextImage.requiredLevel <= mUser.user.level) {
                unlockImages.add(nextImage)
            }
        }
    }
    for (unlockImage in unlockImages) {
        var uImage = UserAlbumEntity(mUser.user.id, unlockImage.albumId, unlockImage.imageId);
        if (DBJPA.save(uImage)) mUser.resources.addImage(uImage)
    }
    return unlockImages
}