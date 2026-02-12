package monster.dao;

import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.CfgLimitFunction;
import monster.config.CfgWarClan;
import monster.dao.mapping.*;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@SuppressWarnings("unchecked")
public class WarClanDAO {

    private void closeSession(EntityManager session) {
        DBJPA.closeSession(session);
    }

    public boolean sortMember(int clanId, int warId, List<Integer> userIds) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            String strIds = userIds.stream().map(value -> String.valueOf(value)).collect(Collectors.joining(","));
            session.createNativeQuery("update war_clan_user set status=0 where clan_id=" + clanId + " and war_id=" + warId).executeUpdate();
            session.createNativeQuery("update war_clan_user set status=1 where clan_id=" + clanId + " and war_id=" + warId + " and user_id in (" + strIds + ")").executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }

    public boolean updateOpponent(WarClanLogEntity clan, WarClanLogEntity oppClan) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();

            Query query1 = session.createNativeQuery("update war_clan_log clan_opp=:clanOpp, opp_name=:clanName, server_opp=:serverId where clan_id=:clanId and war_id=:warId");
            query1.setParameter("clanOpp", oppClan.getClanId());
            query1.setParameter("clanName", oppClan.getClanName());
            query1.setParameter("serverId", oppClan.getServerId());
            query1.setParameter("clanId", clan.getClanId());
            query1.setParameter("warId", clan.getWarId());
            query1.executeUpdate();

            Query query2 = session.createNativeQuery("update war_clan_log clan_opp=:clanOpp, opp_name=:clanName, server_opp=:serverId where clan_id=:clanId and war_id=:warId");
            query2.setParameter("clanOpp", clan.getClanId());
            query2.setParameter("clanName", clan.getClanName());
            query2.setParameter("serverId", clan.getServerId());
            query2.setParameter("clanId", oppClan.getClanId());
            query2.setParameter("warId", oppClan.getWarId());
            query2.executeUpdate();

            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }

    public List<WarClanLogEntity> getPreparedWarClan(int warId, int member) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select * from war_clan_log where war_id=:warId and member=:member and member <= member_register", WarClanLogEntity.class);
            query.setParameter("warId", warId);
            query.setParameter("member", member);
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return null;
    }

    public boolean saveWarUser(WarClanUserEntity warUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update war_clan_log set member_register=member_register+1 where clan_id=" + warUser.getClanId() + " and war_id=" + warUser.getWarId()).executeUpdate();
            session.persist(warUser);
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }

    public List<WarClanAttackLogEntity> getWarClanActivity(int clanId, int warId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from war_clan_attack_log where war_id=" + warId + " and (atk_clan_id=" + clanId + " or def_clan_id=" + clanId + ") order by id desc", WarClanAttackLogEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return null;
    }

    public boolean saveLogAttack(WarClanAttackLogEntity attackLog) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.persist(attackLog);
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }

    public boolean updateClanMember(int warId, int clanId, String strIds) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update war_clan_user set status=0 where clan_id=" + clanId + " and war_id=" + warId).executeUpdate();
            session.createNativeQuery("update war_clan_user set status=2 where clan_id=" + clanId + " and war_id=" + warId + " and user_id in (" + strIds + ")").executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }

    public void addClanCommonBonus(int clanId, String msg, String bonus, int number) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.persist(new ClanBattleBonusEntity(clanId, msg, bonus, number));
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public void updateClanAwardReceive(int warId, int clanId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().commit();
            session.createNativeQuery("update war_clan_award_log set receive = " + true + " where clan_id=" + clanId + " and war_id=" + warId).executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public void deleteOldClanAwardLog(int daydif) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("delete from war_clan_award_log where war_id < " + (daydif - 2)).executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public List<ClanEntity> clearClanRank() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update clan set `rank`=0 where `rank` > 0");
            session.getTransaction().commit();
            return session.createNativeQuery("select * from clan order by point desc, flag desc limit 16;", ClanEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return null;
    }

    public List<WarClanLogEntity> getListClanWar(int warId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from war_clan_log where war_id=" + warId, WarClanLogEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return new ArrayList<>();
    }

    public void updateClanWarPoint(int clanId, int point, int flag) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update clan set point = point + " + point + ", flag = flag + " + flag + " where id = " + clanId).executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public void insertClanWarHisTory(WarClanHistoryEntity obj) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.persist(obj);
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            closeSession(session);
        }
    }

    public void updateWinClanWarAward(int serverId, int clanId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update war_clan_award_log set win = true where clan_id = " + clanId + " and server_id = " + serverId).executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public void resetUserData() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("delete from war_clan_log").executeUpdate();
            session.createNativeQuery("delete from war_clan_user").executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public List<ClanEntity> getListSortedPointClan() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from clan", ClanEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return new ArrayList<ClanEntity>();
    }

    public void updateRankClan(int serverId, int clanId, int rank) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update clan set `rank`=" + rank + " where id=" + clanId).executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public List<ClanEntity> getListValidClan(int requiredMember) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from clan where server>3 and level>=" +
                    CfgLimitFunction.config.guildLevel.war + " and member>=" + requiredMember + " order by attack_power desc", ClanEntity.class).getResultList();
//            return session.createNativeQuery("select * from clan where id in(199, 200) order by attack_power desc", ClanEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return new ArrayList<ClanEntity>();
    }

    public List<ClanEntity> getListValidClanTest(int requiredMember) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from clan where id in(13019,1000) order by attack_power desc", ClanEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return new ArrayList<ClanEntity>();
    }

    public List<WarClanHistoryEntity> getWarHistory(int clanId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from war_clan_history where clan_id =" + clanId + " order by id desc", WarClanHistoryEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return new ArrayList<>();
    }

    public List<WarClanHistoryEntity> getWarHistoryLimit(int clanId, int limit) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from war_clan_history where clan_id =" + clanId + " or opp_id = " + clanId + " order by id desc limit 0," + limit, WarClanHistoryEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return new ArrayList<>();
    }

    public List<UserEntity> getListSortedUser(int clanId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from user where clan = " + clanId + " order by level desc,power desc", UserEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return new ArrayList<UserEntity>();
    }

    public void insertWarClanUserEntityr(WarClanUserEntity obj) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.persist(obj);
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            closeSession(session);
        }
    }

    public void insertWarClanLogEntity(WarClanLogEntity obj) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.persist(obj);
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            closeSession(session);
        }
    }

    public void deleteReceiveClanAwardLog(int userId, int serverId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("delete from war_clan_award_log where user_id = " + userId + " and server_id = " + serverId).executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public WarClanLogEntity getClanWarLog(int warId, int clanId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<WarClanLogEntity> aLog = session.createNativeQuery("select * from war_clan_log where clan_id = " + clanId + " and war_id = " + warId, WarClanLogEntity.class).getResultList();
            return aLog.isEmpty() ? null : aLog.get(0);
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return null;
    }

    public List<WarClanUserEntity> getListMember(int warId, int clanId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from war_clan_user where clan_id =" + clanId + " and war_id = " + warId, WarClanUserEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return new ArrayList<WarClanUserEntity>();
    }

    public List<WarClanUserEntity> getListSelectMember(int warId, int clanId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from war_clan_user where clan_id =" + clanId + " and war_id = " + warId + " order by status desc", WarClanUserEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return new ArrayList<WarClanUserEntity>();
    }

    public void updateClanWarData(int clanId, int warId, int flag, int flagEarn) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            if (flagEarn == 0) {
                session.createNativeQuery("update war_clan_log set flag =" + flag + ", number_attack=number_attack+1 where clan_id=" + clanId + " and war_id = " + warId).executeUpdate();
            } else {
                session.createNativeQuery("update war_clan_log set last_update=now(), flag =" + flag + ", number_attack=number_attack+1 where clan_id=" + clanId + " and war_id = " + warId).executeUpdate();
            }
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public void updateHeroLevel(int userId, int level, int serverId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update war_clan_user set herolv =? where user_id=? and server_id=?");
            query.setParameter(0, level);
            query.setParameter(1, userId);
            query.setParameter(2, serverId);
            query.executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public void updateMostLost(int userId, String mostLost) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update war_clan_user set most_lost=:mostLost where user_id=:userId and war_id=:warId");
            query.setParameter("mostLost", mostLost);
            query.setParameter("userId", userId);
            query.setParameter("warId", CfgWarClan.getWarId());
            query.executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public void updateTurnAtk(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update war_clan_user set turnatk = turnatk+1 where user_id=:userId and war_id=:warId");
            query.setParameter("userId", userId);
            query.setParameter("warId", CfgWarClan.getWarId());
            query.executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

    public void updateAtk(int userId, String atk1, String atk2) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update war_clan_user set atk1=:atk1,atk2=:atk2, number_atk=number_atk+1 where user_id=:userId and war_id=:warId");
            query.setParameter("atk1", atk1);
            query.setParameter("atk2", atk2);
            query.setParameter("userId", userId);
            query.setParameter("warId", CfgWarClan.getWarId());
            query.executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
    }

}
