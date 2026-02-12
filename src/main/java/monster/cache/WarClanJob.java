package monster.cache;

import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.GUtil;
import grep.log.Config;
import grep.log.Logs;
import monster.cache.memcached.MCache;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.MaterialType;
import monster.config.penum.TeamType;
import monster.dao.ClanDAO;
import monster.dao.WarClanDAO;
import monster.dao.mapping.*;
import monster.dao.mapping.main.ConfigEntity;
import monster.server.AppConfig;
import monster.server.Main;
import monster.service.db.DBResource;
import monster.service.monitor.Telegram;
import monster.service.user.Bonus;
import monster.service.user.UserTeam;
import monster.util.DBHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Created by TienQuang on 11/7/2014.
 */
public class WarClanJob {
    String KeyWarClanRank = "warclanrank:", KeyWarClanLog = "warclanlog:", KeyBattleLog = "warbattlelog:", KeyClanTurnAtk = "warclanturnatk:",
            KeyUserTeam = "warclanteam:", KeyUserListHero = "warclanlisthero:", KeyUserSupport = "warclansup:", KeyClanResults = "warclanres:";
    int MemberRequire = 20;//10;
    int VoDanh_Clan = 0, VoDanh_Point = 0;
    int TinhAnh_Clan = 1, TinhAnh_Point = 20;
    int BaVuong_Clan = 2, BaVuong_Point = 40;
    int ThanChien_Clan = 3, ThanChien_Point = 65;
    int VoSong_Clan = 4, VoSong_Point = 100;
    SimpleDateFormat sdf = new SimpleDateFormat("ddMMyyyy");
    WarClanDAO dao = new WarClanDAO();
    boolean preparedData = true;

    public static void main(String args[]) throws Exception {
        new WarClanJob().process();
        System.exit(0);
    }

    private void process() throws Exception {
        // config for event
        AppConfig.load("config.json");
        Config.load("config.xml");
        CfgServer.serverId = Config.getInt("config.server.id");
        CfgServer.serverType = Config.getString("config.server.type");
        DBJPA.init("grepjob1");
        DBJPA2.init("grepjob2");
        DBResource.getInstance().init("resource");
        initConfig();

        int warId = CfgWarClan.getWarId();
        System.out.println("warId = " + warId);
        System.out.println("CfgWarClan.isPreparedDay() = " + CfgWarClan.isPreparedDay());
        if (CfgWarClan.isPreparedDay()) {
            findOpponent(warId);
        } else if (CfgWarClan.isAwardDay()) {
            updateWarResult(warId);
            updateClanRank();
        }
    }

    private void initConfig() throws Exception {
        Main.initConfig();
        CfgServer.loadConfig(((ConfigEntity) DBJPA.getUnique(CfgServer.DB_MAIN + "config", ConfigEntity.class, "k", "config_server")).getV());
        CfgWarClan.loadConfig(((ConfigEntity) DBJPA.getUnique(CfgServer.DB_MAIN + "config", ConfigEntity.class, "k", "config_warClan")).getV());
        CfgLimitFunction.loadConfig(((ConfigEntity) DBJPA.getUnique(CfgServer.DB_MAIN + "config", ConfigEntity.class, "k", "config_limitFunction")).getV());
    }

    private void sendRewardClanNoOpponent(int warId, ClanEntity clanEntity) {
        try {
            WarClanHistoryEntity myRes = new WarClanHistoryEntity(warId, clanEntity.getId(), clanEntity.getServer(), 0, 0,
                    "", "", 0, 0);
            DBJPA.save(myRes);
            int warCoin = 1000;
            if (clanEntity == null || clanEntity.getRaidLevel() == 0) warCoin = CfgClanRaid.config.final10Coin.get(0);
            else if (clanEntity.getRaidLevel() >= CfgClanRaid.config.final10Coin.size())
                warCoin = CfgClanRaid.config.final10Coin.get(CfgClanRaid.config.final10Coin.size() - 1);
            else warCoin = CfgClanRaid.config.final10Coin.get(clanEntity.getRaidLevel() - 1);

            int guildCoin = warCoin;
            List<UserEntity> aWarUser = new ClanDAO().getListMember(clanEntity.getId());
            List<String> aSql = new ArrayList<>();
            aWarUser.forEach(user -> {
                aSql.add(DBHelper.sqlMail(user.getId(), Lang.getTitle("title_war_clan_reward"), Lang.getTitle("content_war_clan_reward"), Bonus.viewMaterial(MaterialType.GUILD_COIN, guildCoin).toString()));
//                aSql.add(DBHelper.sqlMail(user.getId(), "Phần thưởng Hạm Đội Chiến", "Chúc mừng bạn đã chiến thắng (không tìm thấy đối thủ phù hợp)", Bonus.viewMaterial(MaterialType.GUILD_COIN, guildCoin).toString()));
            });
            DBJPA2.rawSQL(aSql);
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(String.format("sendRewardClanNoOpponent warId=%s, clanId=%s -> ", warId, clanEntity.getId(), GUtil.exToString(ex)));
        }
    }

    public void updateClanRank() {
        WarClanDAO gDAO = new WarClanDAO();
        List<ClanEntity> aClan = gDAO.clearClanRank();
        for (int i = 0; i < aClan.size(); i++) {
            gDAO.updateRankClan(aClan.get(i).getServer(), aClan.get(i).getId(), i + 1);
        }
    }

    public void findOpponentTest(int warId) {
        int fixMember = CfgWarClan.config.memberRequired.get(0).intValue();
        int numberHistory = 5;
        List<ClanEntity> aClan = dao.getListValidClanTest(fixMember);
        List<Integer> solvedClan = new ArrayList<>();
        for (int i = 0; i < aClan.size(); i++) {
            ClanEntity clan = aClan.get(i);
            if (!solvedClan.contains(clan.getId())) {
                List<WarClanHistoryEntity> lastOppClan = dao.getWarHistoryLimit(clan.getId(), numberHistory); // numberHistory clan gần đây để không gặp lại
                List<Integer> lastOppId = lastOppClan.stream().map(WarClanHistoryEntity::getClanId).collect(Collectors.toList());
                for (int index = i + 1; index < aClan.size(); index++) {
                    ClanEntity oppClan = aClan.get(index);
                    if (!solvedClan.contains(oppClan.getId())
                            && !lastOppId.contains(oppClan.getId())
                            && oppClan.getId() != clan.getId()) {
                        matchClan(warId, solvedClan, clan, oppClan, fixMember);
                        break;
                    }
                }
            }
        }
    }

    public ClanEntity findClan(List<ClanEntity> aClan, int id) {
        return aClan.stream().filter(clanEntity -> clanEntity.getId() == id).findFirst().orElse(null);
    }

    public void findOpponent(int warId) {
        int fixMember = CfgWarClan.config.memberRequired.get(0).intValue();
        int numberHistory = 5;
        List<ClanEntity> aClan = dao.getListValidClan(fixMember);
        List<Integer> solvedClanId = new ArrayList<>();

        System.out.println("aClan = " + aClan.size());
        Telegram.sendNotify(String.format("Hạm chiến đăng ký: %s hạm", aClan.size()));

        String manualMatch = ((ConfigEntity) DBJPA.getUnique(CfgServer.DB_MAIN + "config", ConfigEntity.class, "k", "warClanMatch")).getV();
        System.out.println("manualMatch = " + manualMatch);
        if (manualMatch != null && manualMatch.length() > 0) {
            try {
                DBJPA.update(CfgServer.DB_MAIN + "config", Arrays.asList("v", ""), Arrays.asList("k", "warClanMatch"));
                String[] tmp = manualMatch.split(",");
                for (int i = 0; i < tmp.length; i += 2) {
                    ClanEntity clan1 = findClan(aClan, new Integer(tmp[i]));
                    ClanEntity clan2 = findClan(aClan, new Integer(tmp[i + 1]));
                    if (clan1 != null && clan2 != null) {
                        matchClan(warId, solvedClanId, clan1, clan2, fixMember);
                    }
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }

        for (int i = 0; i < aClan.size(); i++) {
            ClanEntity clan = aClan.get(i);
            if (!solvedClanId.contains(clan.getId())) {
                List<WarClanHistoryEntity> lastOppClan = dao.getWarHistoryLimit(clan.getId(), numberHistory); // numberHistory clan gần đây để không gặp lại
                List<Integer> lastOppId = lastOppClan.stream().map(WarClanHistoryEntity::getClanId).collect(Collectors.toList());
                for (int index = i + 1; index < aClan.size(); index++) {
                    ClanEntity oppClan = aClan.get(index);
                    if (!solvedClanId.contains(oppClan.getId())
                            && !lastOppId.contains(oppClan.getId())
                            && oppClan.getId() != clan.getId()) {
                        matchClan(warId, solvedClanId, clan, oppClan, fixMember);
                        break;
                    }
                }
                if (!solvedClanId.contains(clan.getId())) {
                    System.out.println("===> no opp = " + clan.getId() + " " + clan.getName());
                    Telegram.sendNotify(String.format("Hạm đội không tìm được đối thủ %s (%s)", clan.getName(), clan.getId()));
                }
            }
        }
        Telegram.sendNotify("Hạm chiến ghép cặp xong");
    }

    public void matchClan(int warId, List<Integer> solvedClan, ClanEntity atkClan, ClanEntity defClan, int fixMember) {
        solvedClan.add(atkClan.getId());
        solvedClan.add(defClan.getId());

        System.out.println(String.format("Match clan %s - %s", atkClan.getId(), defClan.getId()));
        List<UserEntity> atkMember = dao.getListSortedUser(atkClan.getId());
        List<UserEntity> defMember = dao.getListSortedUser(defClan.getId());

        fixMember = Math.min(atkMember.size(), defMember.size());

        for (int i = 0; i < atkMember.size(); i++) {
            try {
                UserEntity user = atkMember.get(i);
                WarClanUserEntity warUser = new WarClanUserEntity(warId, user.getId(), user.getClan(), user.getServer(),
                        user.getClanPosition(), user.getUsername(), user.getName(), user.getLevel());
                if (i < fixMember) warUser.setStatus(1);
                warUser.setAvatar(user.getAvatar());
                UserTeamEntity team = UserTeam.getTeam(user.getId(), TeamType.CAMPAIGN);
                if (team != null) warUser.setDataHero(team.getData());
                DBJPA.save(warUser);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        for (int i = 0; i < defMember.size(); i++) {
            try {
                UserEntity user = defMember.get(i);
                WarClanUserEntity warUser = new WarClanUserEntity(warId, user.getId(), user.getClan(), user.getServer(),
                        user.getClanPosition(), user.getUsername(), user.getName(), user.getLevel());
                if (i < fixMember) warUser.setStatus(1);
                warUser.setAvatar(user.getAvatar());
                UserTeamEntity team = UserTeam.getTeam(user.getId(), TeamType.CAMPAIGN);
                if (team != null) warUser.setDataHero(team.getData());
                DBJPA.save(warUser);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        DBJPA.save(new WarClanLogEntity(warId, atkClan, defClan, fixMember));
        DBJPA.save(new WarClanLogEntity(warId, defClan, atkClan, fixMember));
    }

    public void updateWarResult(int warId) {
        WarClanDAO gDao = new WarClanDAO();
        List<WarClanLogEntity> listClan = gDao.getListClanWar(warId);
        List<Integer> resolvedClan = new ArrayList<>();
        System.out.println("listClan.size() = " + listClan.size());
        Telegram.sendNotify(String.format("Hạm chiến trao thưởng %s hạm", listClan.size()));
        // update ket qua
        for (int i = 0; i < listClan.size(); i++) {
            WarClanLogEntity obj = listClan.get(i);
            WarClanLogEntity oppObj = null;
            if (!resolvedClan.contains(obj.getClanId())) {
                oppObj = listClan.stream().filter(warLog -> warLog.getClanId() == obj.getClanOpp() && warLog.getServerId() == obj.getServerOpp()).findFirst().orElse(null);

                int clanFlag = obj.getFlag();
                int clanOppFlag = oppObj.getFlag();
                int clanPoint = 0;
                int clanOppPoint = 0;
                WarClanHistoryEntity myRes = new WarClanHistoryEntity(obj.getWarId(), obj.getClanId(), obj.getServerId(), obj.getClanOpp(), obj.getServerOpp(),
                        obj.getClanName(), obj.getOppName(), clanFlag, clanOppFlag);
                WarClanHistoryEntity oppRes = new WarClanHistoryEntity(obj.getWarId(), obj.getClanOpp(), obj.getServerOpp(), obj.getClanId(), obj.getServerId(),
                        obj.getOppName(), obj.getClanName(), clanOppFlag, clanFlag);
                if (clanFlag > clanOppFlag) {
                    clanPoint = 3;
                    myRes.setResult(2);
                } else if (clanFlag == clanOppFlag) {
                    if (clanFlag != 0) {
                        if (obj.getLastUpdate().before(oppObj.getLastUpdate())) {
                            clanPoint = 3;
                            myRes.setResult(2);
                        } else {
                            clanOppPoint = 3;
                            oppRes.setResult(2);
                        }
                    }
                } else {
                    clanOppPoint = 3;
                    oppRes.setResult(2);
                }
                System.out.println(String.format("%s %s F%s - F%s %s %s", myRes.getClanName(), myRes.getResult(), myRes.getFlag(), oppRes.getFlag(), oppRes.getResult(), oppRes.getClanName()));
                if (clanFlag != 0 || clanOppFlag != 0) {
                    gDao.updateClanWarPoint(obj.getClanId(), clanPoint, clanFlag);
                    gDao.updateClanWarPoint(oppObj.getClanId(), clanOppPoint, clanOppFlag);
                    gDao.insertClanWarHisTory(myRes);
                    gDao.insertClanWarHisTory(oppRes);
                }
                resolvedClan.add(obj.getClanId());
                resolvedClan.add(oppObj.getClanId());
//                //
                String title = String.format(Lang.getTitle("title_war_clan"),
                        myRes.getClanName(), myRes.getOppName(), myRes.getResult() == 2 ? myRes.getClanName() : myRes.getOppName());
                sendClanWarReward(warId, obj, myRes.getResult() == 2, title);
                sendClanWarReward(warId, oppObj, oppRes.getResult() == 2, title);
            }
        }
        Telegram.sendNotify("Hạm chiến trao thưởng xong");
    }

    private void sendClanWarReward(int warId, WarClanLogEntity clanLog, boolean isWin, String title) {
        int clanId = clanLog.getClanId();
        ClanEntity clanEntity = (ClanEntity) DBJPA.getUnique("clan", ClanEntity.class, "id", clanId);
        if (isWin) {
            DBJPA.update("update clan set win_straight=win_straight+1,loose_straight=0 where id=" + clanId);
        } else {
            DBJPA.update("update clan set win_straight=0,loose_straight=loose_straight+1 where id=" + clanId);
        }
        int warCoin = 1000;
        if (clanEntity == null || clanEntity.getRaidLevel() == 0) warCoin = CfgClanRaid.config.final10Coin.get(0);
        else if (clanEntity.getRaidLevel() >= CfgClanRaid.config.final10Coin.size())
            warCoin = CfgClanRaid.config.final10Coin.get(CfgClanRaid.config.final10Coin.size() - 1);
        else warCoin = CfgClanRaid.config.final10Coin.get(clanEntity.getRaidLevel() - 1);

        int guildCoin = isWin ? warCoin : warCoin / 2;
        WarClanDAO gDAO = new WarClanDAO();
        List<WarClanUserEntity> aWarUser = gDAO.getListMember(warId, clanId);
        List<String> aSql = new ArrayList<>();
        aWarUser.forEach(user -> {
            aSql.add(DBHelper.sqlMail(user.getUserId(), Lang.getTitle("title_war_clan_reward"), title, Bonus.viewMaterial(MaterialType.GUILD_COIN, guildCoin).toString()));
//            aSql.add(DBHelper.sqlMail(user.getUserId(), "Phần thưởng Hạm Đội Chiến", title.replaceAll("\\\\", ""), Bonus.viewMaterial(MaterialType.GUILD_COIN, guildCoin).toString()));
        });
        DBJPA2.rawSQL(aSql);
    }

    private void sortedClan() {
        WarClanDAO gDao = new WarClanDAO();

        // xep hang
        List<ClanEntity> lstPointClan = gDao.getListSortedPointClan();

        Collections.sort(lstPointClan, (o1, o2) -> {
            if (o1.getPoint() < o2.getPoint()) {
                return 1;
            }
            if (o1.getPoint() > o2.getPoint()) {
                return -1;
            }
            if (o1.getFlag() < o2.getFlag()) {
                return 1;
            }
            if (o1.getFlag() > o2.getFlag()) {
                return -1;
            }
            return 0;
        });

        // xep hang vo song
        int numThanChien = 0;
        if (lstPointClan.size() > 0) {
            ClanEntity tmpClan = lstPointClan.get(0);
            System.out.println(tmpClan.getFlag());
            if (tmpClan.getPoint() >= VoSong_Point) {
                if (tmpClan.getRank() != VoSong_Clan) {
                    gDao.updateRankClan(tmpClan.getServer(), tmpClan.getId(), VoSong_Clan);
                    tmpClan.setRank(VoSong_Clan);
                }
            } else if (tmpClan.getPoint() >= ThanChien_Point) {
                if (tmpClan.getRank() != ThanChien_Clan) {
                    gDao.updateRankClan(tmpClan.getServer(), tmpClan.getId(), ThanChien_Clan);
                    tmpClan.setRank(ThanChien_Clan);
                }
                numThanChien++;
            } else {
                if (tmpClan.getPoint() >= BaVuong_Point) {
                    if (tmpClan.getRank() != BaVuong_Clan) {
                        gDao.updateRankClan(tmpClan.getServer(), tmpClan.getId(), BaVuong_Clan);
                        tmpClan.setRank(BaVuong_Clan);
                    }
                } else if (tmpClan.getPoint() >= TinhAnh_Point) {
                    if (tmpClan.getRank() != TinhAnh_Clan) {
                        gDao.updateRankClan(tmpClan.getServer(), tmpClan.getId(), TinhAnh_Clan);
                        tmpClan.setRank(TinhAnh_Clan);
                    }
                }
            }
        }
        for (int i = 1; i < lstPointClan.size(); i++) {
            ClanEntity tmpClan = lstPointClan.get(i);
            if (numThanChien < 2 && tmpClan.getPoint() >= ThanChien_Point) {
                if (tmpClan.getRank() != ThanChien_Clan) {
                    gDao.updateRankClan(tmpClan.getServer(), tmpClan.getId(), ThanChien_Clan);
                    tmpClan.setRank(ThanChien_Clan);
                }
                numThanChien++;
            } else {
                if (tmpClan.getPoint() >= BaVuong_Point) {
                    if (tmpClan.getRank() != BaVuong_Clan) {
                        gDao.updateRankClan(tmpClan.getServer(), tmpClan.getId(), BaVuong_Clan);
                        tmpClan.setRank(BaVuong_Clan);
                    }
                } else if (tmpClan.getPoint() >= TinhAnh_Point) {
                    if (tmpClan.getRank() != TinhAnh_Clan) {
                        gDao.updateRankClan(tmpClan.getServer(), tmpClan.getId(), TinhAnh_Clan);
                        tmpClan.setRank(TinhAnh_Clan);
                    }
                }
            }
        }

        lstPointClan = new ArrayList<>(lstPointClan.subList(0, 10));
        for (int i = 0; i < lstPointClan.size(); i++) {
            lstPointClan.get(i).setName("[s" + lstPointClan.get(i).getServer() + "]" + lstPointClan.get(i).getName());
        }
        MCache.getInstance().setNormal(KeyWarClanRank, lstPointClan, MCache.EXPIRE_1D * 2);
    }

    public void backupMatchClan(int warId, List<Integer> solvedClan, WarClanLogEntity clan, WarClanLogEntity oppClan) {
        solvedClan.add(clan.getClanId());
        solvedClan.add(oppClan.getClanId());

        System.out.println(String.format("Match clan %s - %s", clan.getClanId(), oppClan.getClanId()));
        if (dao.updateOpponent(clan, oppClan)) {

        }
    }

    private void backupFindOpponentNewWar(int warId) {
        int fixMember = CfgWarClan.config.memberRequired.get(0).intValue();
        List<WarClanLogEntity> aClan = dao.getPreparedWarClan(warId, fixMember);
        List<Integer> solvedClan = new ArrayList<>();
        for (int i = 0; i < aClan.size(); i++) {
            WarClanLogEntity clan = aClan.get(i);
            if (!solvedClan.contains(clan.getClanId())) {
                List<WarClanHistoryEntity> lastOppClan = dao.getWarHistoryLimit(clan.getClanId(), fixMember); // 10 clan gan day
                List<Integer> lastOppId = lastOppClan.stream().map(WarClanHistoryEntity::getClanId).collect(Collectors.toList());

                for (int index = i + 1; index < aClan.size(); index++) {
                    WarClanLogEntity oppClan = aClan.get(index);
                    if (!solvedClan.contains(oppClan.getClanId())
                            && !lastOppId.contains(oppClan.getClanId())
                            && oppClan.getClanId() != clan.getClanId()) {
                        backupMatchClan(warId, solvedClan, clan, oppClan);
                        break;
                    }
                }
            }
        }
    }
}
