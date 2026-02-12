package monster.object;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.GsonUtil;
import grep.log.Logs;
import lombok.Getter;
import monster.service.Services;
import monster.task.dbcache.MaterialCache;
import monster.config.penum.ItemType;
import monster.config.penum.MaterialType;
import monster.dao.mapping.*;
import monster.service.resource.ResArtifact;

import java.io.Serializable;
import java.util.*;

/**
 * Created by vieth_000 on 1/19/2017.
 */
public class UserResources implements Serializable {

    MyUser mUser;
    public List<UserAlbumEntity> images;
    public List<UserHeroEntity> heroes;
    public List<UserItemEntity> items;
    public List<UserArtifactEntity> artifacts;
    public List<UserMaterialEntity> materials;

    @Getter
    Map<Integer, UserHeroEntity> mHero = new HashMap<>();
    Map<Integer, UserItemEntity> mItem = new HashMap<>();
    Map<String, UserArtifactEntity> mArtifact = new HashMap<>();
    Map<String, UserMaterialEntity> mMaterial = new HashMap<>();
    public Map<String, UserAlbumEntity> mImage = new HashMap<>();
    Map<Integer, UserSkinEntity> mSkin;
    @Getter
    Map<Integer, UserPetEntity> mPet = new HashMap<>();

    public UserResources(MyUser mUser) {
        this.mUser = mUser;
    }

    public UserHeroEntity[] getTeam(List<Long> aLong) {
        List<Long> used = new ArrayList<>();
        UserHeroEntity[] hero = new UserHeroEntity[6];
        for (int i = 0; i < aLong.size(); i++) {
            if (aLong.get(i) > 0 && !used.contains(aLong.get(i))) {
                used.add(aLong.get(i));
                hero[i] = mHero.get(aLong.get(i).intValue());
            }
        }
        return hero;
    }

    public boolean isOk(MyUser mUser) {
        try {
            images.forEach(image -> mImage.put(image.key(), image));
            items.forEach(item -> mItem.put(item.getItemId(), item));
//            materials.forEach(material -> mMaterial.put(material.getKey(), material));
            artifacts.forEach(artifact -> mArtifact.put(artifact.getKey(), artifact));
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return false;
    }

    //region using/release using
    public void releaseItem(int itemId) {
        if (getItem(itemId) != null) getItem(itemId).release();
    }

    public void usingItem(int itemId) {
        if (getItem(itemId) != null) getItem(itemId).using();
    }

    public void releaseArtifact(int id, int star) {
        UserArtifactEntity artifact = getArtifact(id, star);
        if (artifact != null) artifact.release();
    }

    public void usingArtifact(int id, int star) {
        UserArtifactEntity artifact = getArtifact(id, star);
        if (artifact != null) artifact.using();
    }
    //

    //region get resources
    public UserSkinEntity getSkin(int idSkin) {
        return mSkin.get(idSkin);
    }

    public UserAlbumEntity getImage(int albumId, int imageId) {
        return mImage.get(String.format("%s_%s", albumId, imageId));
    }

    public UserPetEntity getPet(int id) {
        return mPet.get(id);
    }

    public UserItemEntity getItem(int itemId) {
        return mItem.get(itemId);
    }

    public UserArtifactEntity getArtifact(JsonArray arrItem) {
        return getArtifact(arrItem.get(ResArtifact.SLOT_ID).getAsInt(), arrItem.get(ResArtifact.SLOT_STAR).getAsInt());
    }

    public UserArtifactEntity getArtifact(int artifactId, int star) {
        if (artifactId == 0 && star == 0) {
            return null;
        }
        UserArtifactEntity uArtifact = mArtifact.get(String.format("%s_%s", artifactId, star));
        if (uArtifact == null) {
            uArtifact = new UserArtifactEntity(mUser.getUser().getId(), artifactId, star);
            if (!DBJPA.save(uArtifact)) return null;
            addArtifact(uArtifact);
        }
        return uArtifact;
    }

    public UserHeroEntity getHero(int idHero) {
        return mHero.get(idHero);
    }

    public UserMaterialEntity getMaterial(MaterialType mType) {
        return getMaterial(mType.type, mType.id);
    }

    public UserMaterialEntity getMaterial(int typeId, int materialId) {
        UserMaterialEntity material = mMaterial.get(String.format("%s_%s", typeId, materialId));
        if (material == null && materialId > 0) {
            material = new UserMaterialEntity(mUser.getUser().getId(), typeId, materialId, 0);
            if (!DBJPA2.save(material)) return null;
            addMaterial(material);
        }
        return material;
    }

    public boolean hasHero(int heroId) {
        return mHero.containsKey(heroId);
    }

    public boolean hasArtifact(String key) {
        return mArtifact.containsKey(key);
    }

    public boolean hasItem(int itemId) {
        return mItem.containsKey(itemId);
    }
    //endregion

    //region add|remove new resources
    public void addImage(UserAlbumEntity uImage) {
        if (!mImage.containsKey(uImage.key())) {
            mImage.put(uImage.key(), uImage);
            images.add(uImage);
        }
    }

    public void addPet(UserPetEntity uPet) {
        mPet.put(uPet.getPetId(), uPet);
    }

    public void addItem(UserItemEntity uItem) {
        if (!mItem.containsKey(uItem.getItemId())) {
            mItem.put(uItem.getItemId(), uItem);
            items.add(uItem);
        }
    }

    public void addArtifact(UserArtifactEntity uArtifact) {
        if (!mArtifact.containsKey(uArtifact.getKey())) {
            mArtifact.put(uArtifact.getKey(), uArtifact);
            artifacts.add(uArtifact);
        }
    }

    public void addHero(UserHeroEntity uHero) {
        mHero.put(uHero.getId(), uHero);
        heroes.add(uHero);
        uHero.calculatePointHero(mUser);
    }

    public void addMaterial(UserMaterialEntity uMaterial) {
        if (!mMaterial.containsKey(uMaterial.getKey())) {
            materials.add(uMaterial);
            mMaterial.put(uMaterial.getKey(), uMaterial);
//            MaterialCache.getInstance().insertValue(uMaterial);
        }
    }

    public UserHeroEntity removeHero(int heroId) {
        UserHeroEntity uHero = mHero.get(heroId);
        if (uHero != null) {
            heroes.remove(uHero);
            JsonArray arrItem = GsonUtil.parseJsonArray(uHero.getItem());
            for (int i = 0; i < ResArtifact.SLOT_ID; i++)
                if (mItem.containsKey(arrItem.get(i).getAsInt())) mItem.get(arrItem.get(i).getAsInt()).release();

            UserArtifactEntity uArtifact = getArtifact(arrItem);
            if (uArtifact != null) uArtifact.release();
        }
        mHero.remove(heroId);
        return uHero;
    }
    //endregion

    //region SET DATA
    public void setMPet(List<UserPetEntity> aPet) {
        aPet.forEach(pet -> mPet.put(pet.getPetId(), pet));
    }
    //endregion

    //region Getter & Init
    public List<UserHeroEntity> getHeroes() {
        if (heroes == null) {
            heroes = DBJPA.getList("user_hero", Arrays.asList("user_id", mUser.getUser().getId()), "", UserHeroEntity.class);
            heroes.forEach(hero -> {
                hero.calculatePointHero(mUser);
                mHero.put(hero.getId(), hero);
                JsonArray arrItem = new JsonParser().parse(hero.getItem()).getAsJsonArray();
                for (int i = 0; i < ItemType.ARTIFACT.value; i++) {
                    UserItemEntity uItem = mItem.get(arrItem.get(i).getAsInt());
                    if (uItem != null) uItem.using();
                }
                UserArtifactEntity uArtifact = mArtifact.get(arrItem.get(ItemType.ARTIFACT.value).getAsInt() + "_" + arrItem.get(ItemType.ARTIFACT.value + 1).getAsInt());
                if (uArtifact != null) uArtifact.using();

                Map<Integer, UserSkinEntity> mSkin = getMSKin();
                if (mSkin != null && mSkin.containsKey(hero.getSkin())) mSkin.get(hero.getSkin()).using();
            });
            Services.heroService.checkLockedHero(mUser.getUser().getId(), heroes);
        }
        return heroes;
    }

    public List<UserMaterialEntity> getMaterials() {
//        if (materials == null) {
//            materials = DBJPA.getList("user_material", Arrays.asList("user_id", mUser.getUser().getId()), "", UserMaterialEntity.class);
//            materials.forEach(material -> mMaterial.put(material.getKey(), material));
//        }
//        return materials;
        if (materials == null) {
            materials = MaterialCache.getInstance().getMaterials(mUser.getUser().getId());
            materials.forEach(material -> mMaterial.put(material.getKey(), material));
        }
        return materials;
    }

    public Map<Integer, UserSkinEntity> getMSKin() {
        if (mSkin == null) {
            mSkin = new HashMap<>();
            List<UserSkinEntity> skins = DBJPA.getList("user_skin", Arrays.asList("user_id", mUser.getUser().getId()), "", UserSkinEntity.class);
            skins.forEach(skin -> mSkin.put(skin.getSkinId(), skin));
        }
        return mSkin;
    }
    //endregion
}
