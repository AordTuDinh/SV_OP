package monster.dao.mapping.main;

import grep.helper.StringHelper;
import lombok.Data;
import monster.config.CfgUser;

import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
@Data
public class MainUserEntity {
    @Id
    private int id;
    private String username, cp, subcp, os, osVersion;
    private String udid, lastUdid, version;
    private String usernameLink;

    public boolean isRegisterAccount() {
        if (CfgUser.isRegisterAccount(username)) return true;
        return !StringHelper.isEmpty(usernameLink);
    }
}
