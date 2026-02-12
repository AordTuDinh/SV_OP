package monster.object;

import grep.log.Logs;
import monster.dao.mapping.UserHeroExpertEntity;
import monster.service.battle.dependence.BattleResultEntityNew;
import monster.service.battle.dependence.entity.SimulateHero;
import monster.service.resource.ResHero;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExpertAnalysis {

    private Map<Integer, ExpertHeroData> mData = new HashMap<>();
    private boolean isWin;
    private int arenaType;

    public ExpertAnalysis(boolean isWin, int arenaType) {
        this.isWin = isWin;
        this.arenaType = arenaType;
    }

    public void update(List<UserHeroExpertEntity> aHeroExpert) {
        mData.forEach((heroId, expertData) -> {
            try {
                UserHeroExpertEntity heroExpert = aHeroExpert.stream().filter(expert -> expert.getHeroId() == heroId).findFirst().orElse(null);
                if (heroExpert != null) {
                    heroExpert.checkUpdateArena(arenaType, isWin, expertData);
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        });
    }

    public void addHero(SimulateHero simulateHero, List<Integer> teammates, int petId) {
        int hero5Star = ResHero.getHero(simulateHero.heroId).getHero5Star();
        if (!mData.containsKey(hero5Star)) mData.put(hero5Star, new ExpertHeroData(hero5Star));
        ExpertHeroData heroData = mData.get(hero5Star);
        heroData.pets.add(petId);
        heroData.teammates.addAll(teammates);
        heroData.add(simulateHero);
    }

    public class ExpertHeroData {
        public int heroId;
        public int number; // Số tướng trong trận
        public List<Long> logDamage = new ArrayList<>(), logDef = new ArrayList<>(), logHeal = new ArrayList<>();
        public List<Integer> numberKill = new ArrayList<>();
        public List<Integer> cntNormalAtk = new ArrayList<>();
        public List<Integer> cntSkillAtk = new ArrayList<>();
        public List<Integer> cntCounterAtk = new ArrayList<>();
        public List<Integer> pets = new ArrayList<>();
        public List<Integer> teammates = new ArrayList<>();

        public ExpertHeroData(int heroId) {
            this.heroId = heroId;
        }

        private void add(SimulateHero simulateHero) {
            logDamage.add(simulateHero.logDamage);
            logDef.add(simulateHero.logDef);
            logHeal.add(simulateHero.logHeal);
            numberKill.add(simulateHero.numberKill);
            cntNormalAtk.add(simulateHero.cntNormalAtk);
            cntSkillAtk.add(simulateHero.cntActiveSkill);
            cntCounterAtk.add(simulateHero.cntCounterAtk);
            number++;
        }

        public long getMaxDamage() {
            return logDamage.stream().mapToLong(Long::longValue).max().getAsLong();
        }

        public long getTotalDamage() {
            return logDamage.stream().mapToLong(Long::longValue).sum();
        }

        public long getMaxHeal() {
            return logHeal.stream().mapToLong(Long::longValue).max().getAsLong();
        }

        public long getTotalHeal() {
            return logHeal.stream().mapToLong(Long::longValue).sum();
        }

        public long getMaxDef() {
            return logDef.stream().mapToLong(Long::longValue).max().getAsLong();
        }

        public long getTotalDef() {
            return logDef.stream().mapToLong(Long::longValue).sum();
        }

        public int getMaxKill() {
            return numberKill.stream().mapToInt(Integer::intValue).max().getAsInt();
        }

        public int getTotalNormalAttack() {
            return cntNormalAtk.stream().mapToInt(Integer::intValue).sum();
        }

        public int getTotalSkillAttack() {
            return cntSkillAtk.stream().mapToInt(Integer::intValue).sum();
        }

        public int getTotalCounterAttack() {
            return cntCounterAtk.stream().mapToInt(Integer::intValue).sum();
        }
    }

}
