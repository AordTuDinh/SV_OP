package monster.controller.logic

import grep.helper.GsonUtil
import monster.`object`.MyUser
import monster.config.CfgVoid
import monster.config.penum.MaterialType
import monster.dao.mapping.UserHeroEntity
import monster.service.user.Bonus
import kotlin.math.abs

class VoidService {
    fun getUpgradeCost(index: Int, level: Int): List<Long> =
        Bonus.viewMaterial(MaterialType.VOID_STONE, -CfgVoid.voidData.get(index).cost[level])

    fun hasAbove6E5Hero(mUser: MyUser): Boolean = mUser.resources.heroes.filter { it.star == 15 }.count() >= 6
    fun getUpgradeSkillCostHero(index: Int): Int = CfgVoid.config.costHero[index]
    fun getUpgradeSkillCostItem(index: Int): List<Long> {
        val bonus = ArrayList(CfgVoid.config.costItem[index])
        if (!bonus.isEmpty())
            bonus[bonus.size - 1] = -abs(bonus[bonus.size - 1])
        return bonus
    }

    fun getUpgradeSkillCostItemBonus(index: Int): List<Long> = CfgVoid.config.costItemBonus[index]

    fun getMaxVoidLevel(index: Int): Int = CfgVoid.maxVoid[index]

    fun couldUpgrade(uHero: UserHeroEntity, index: Int): Boolean {
        val jsonData = GsonUtil.parseJsonArray(uHero.heroVoid);
        if ((index + 1) % 4 == 0 || uHero.star < 15) return false // chỉ áp dụng cho tướng e5 và nâng cấp void thường
        if (jsonData.get(index).asInt >= getMaxVoidLevel(index)) return false // đã max void ở đây
        if (index < 3) return true // void ban đầu tự mở

        // kiểm tra chưa max skill cũ
        val startIndex = (index / 4 - 1) * 4
        for (i in startIndex..startIndex + 3) {
            println(" $i")
            if (jsonData.get(i).asInt < getMaxVoidLevel(i)) return false
        }
        return true
    }

    fun couldUpgradeVoidSkill(uHero: UserHeroEntity, index: Int): Boolean {
        if ((index + 1) % 4 != 0) return false

        // kiểm tra chưa max skill cũ
        val jsonData = GsonUtil.parseJsonArray(uHero.heroVoid);
        for (i in index - 3 until index) {
            if (jsonData.get(i).asInt < getMaxVoidLevel(i)) return false
        }
        return true
    }
}