package monster.object;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import lombok.Data;
import monster.config.CfgServer;
import monster.config.lang.Lang;
import monster.controller.AHandler;
import monster.dao.mapping.UserDataEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.dao.mapping.UserSummonCounter;
import monster.service.user.Bonus;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import protocol.Pbmethod;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

@SuppressWarnings("unchecked")
@Data
public class MyUser implements Serializable {

    UserDataEntity uData;
    UserResources resources;
    UserEntity user;
    UserSync userSync = new UserSync();
    UserSummonCounter summonCounter;
    Lang lang;
    String session;
    UserCache cache = new UserCache();
    Set<Integer> setNotify = new HashSet<>();
    List<Pbmethod.PbAction> msgNotify = new ArrayList<>();
    List<Long> aBonus = new ArrayList<>();
    String keyCCU = "";
    String version, udid;
    boolean newVersion;
    int counterMemcached; // Tính số lần gọi memcached -> giảm tải memcached
    AtomicBoolean isRunning = new AtomicBoolean(false);

    public MyUser(UserEntity user) {
        this.user = user;
    }

    String blockChat;

    public void setVersion(String version) {
        this.version = version;
        DefaultArtifactVersion minVersion = new DefaultArtifactVersion(CfgServer.getMinVersion());
        if (new DefaultArtifactVersion(version).compareTo(minVersion) >= 0) {
            newVersion = true;
        }
    }

    public boolean checkPrice(AHandler handler, JsonArray price) {
        int index = 0;
        while (index < price.size()) {
            int priceType = price.get(index).getAsInt();
            int length = Bonus.mTypeLength.get(priceType);
            int requiredNumber = Math.abs(price.get(index + length).getAsInt());
            switch (priceType) {
                case Bonus.BONUS_GOLD:
                    if (user.getGold() < requiredNumber) {
                        handler.addErrResponse(handler.getLang(Lang.err_not_enough_gold));
                        return false;
                    }
                    break;
                case Bonus.BONUS_GEM:
                    if (user.getGem() < requiredNumber) {
                        handler.addErrResponse(handler.getLang(Lang.err_not_enough_gem));
                        return false;
                    }
                    break;
                case Bonus.BONUS_MATERIAL:
                    int materialType = price.get(index + 1).getAsInt();
                    int materialId = price.get(index + 2).getAsInt();
                    UserMaterialEntity userMaterial = resources.getMaterial(materialType, materialId);
                    if (userMaterial == null || userMaterial.getNumber() < requiredNumber) {
                        handler.addErrResponse(handler.getLang(Lang.err_not_enough_material));
                        return false;
                    }
                    break;
            }
            price.set(index + length, new JsonPrimitive(-Math.abs(requiredNumber)));
            index += length + 1;
        }
        return true;
    }

    public boolean checkPrice(AHandler handler, JsonArray price, boolean isForNotify) {
        int index = 0;
        while (index < price.size()) {
            int priceType = price.get(index).getAsInt();
            int length = Bonus.mTypeLength.get(priceType);
            int requiredNumber = Math.abs(price.get(index + length).getAsInt());
            switch (priceType) {
                case Bonus.BONUS_GOLD:
                    if (user.getGold() < requiredNumber) {
                        //handler.addErrResponse(handler.getLang(Lang.err_not_enough_gold));
                        return false;
                    }
                    break;
                case Bonus.BONUS_GEM:
                    if (user.getGem() < requiredNumber) {
                        //handler.addErrResponse(handler.getLang(Lang.err_not_enough_gem));
                        return false;
                    }
                    break;
                case Bonus.BONUS_MATERIAL:
                    int materialType = price.get(index + 1).getAsInt();
                    int materialId = price.get(index + 2).getAsInt();
                    UserMaterialEntity userMaterial = resources.getMaterial(materialType, materialId);
                    if (userMaterial == null || userMaterial.getNumber() < requiredNumber) {
                        //handler.addErrResponse(handler.getLang(Lang.err_not_enough_material));
                        return false;
                    }
                    break;
            }
            price.set(index + length, new JsonPrimitive(-Math.abs(requiredNumber)));
            index += length + 1;
        }
        return true;
    }

    public boolean isCallMemcached() {
        if (++counterMemcached % 2 == 0) {
            return true;
        }
        return false;
    }

    public UserResources getResources() {
        return resources;
    }

    public UserEntity getUser() {
        return user;
    }
}
