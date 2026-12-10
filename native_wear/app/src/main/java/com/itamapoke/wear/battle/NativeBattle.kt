package com.itamapoke.wear.battle

import com.itamapoke.wear.core.Core

object NativeBattle : BattleCore {
    override fun promptActive() = Core.tp_wild_prompt_active() != 0
    override fun open() = Core.tp_battle_is_open() != 0
    override fun resolved() = Core.tp_battle_resolved() != 0
    override fun catchPending() =
        Core.tp_battle_catch_offered() != 0 && Core.tp_battle_catch_done() == 0
    override fun attackMenu() = Core.tp_battle_attack_menu_open() != 0

    override fun perform(button: BattleButton) = when (button) {
        BattleButton.Later -> Core.tp_wild_dismiss()
        BattleButton.Fight -> Core.tp_wild_accept()
        BattleButton.Attack -> Core.tp_battle_open_attack_menu()
        BattleButton.Quick -> Core.tp_battle_quick_attack()
        BattleButton.Heavy -> Core.tp_battle_heavy_attack()
        BattleButton.CloseAttacks -> Core.tp_battle_close_attack_menu()
        BattleButton.Dodge -> Core.tp_battle_dodge()
        BattleButton.Rest -> Core.tp_battle_rest()
        BattleButton.Catch -> Core.tp_battle_try_catch()
        BattleButton.Leave -> Core.tp_battle_leave_wild()
        BattleButton.Run, BattleButton.Ok -> Core.tp_battle_close()
    }
}
