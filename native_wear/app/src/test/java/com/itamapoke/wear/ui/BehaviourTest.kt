package com.itamapoke.wear.ui

import com.itamapoke.wear.assets.Tpk2Action
import com.itamapoke.wear.assets.Tpk2Sprite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun sprite(vararg acts: Int): Tpk2Sprite {
    val actions = arrayOfNulls<Tpk2Action>(12)
    for (id in acts) actions[id] = Tpk2Action(1, 1, 2, 1, intArrayOf(100, 100), byteArrayOf(0, 0))
    return Tpk2Sprite(IntArray(1), actions)
}

class BehaviourTest {
    private val rolls = ArrayDeque<Int>()
    private val pet = Behaviour { bound -> (rolls.removeFirstOrNull() ?: 99).coerceAtMost(bound - 1) }
    private val all = sprite(
        Act.idle, Act.walkL, Act.walkR, Act.sleep, Act.eat, Act.hurt, Act.pose, Act.nod, Act.breath,
    )

    @Test fun without_a_sprite_it_stands_in_the_middle() {
        val pose = pet.advance(1_000, null, Mood.happy)
        assertEquals(Act.idle, pose.act)
        assertEquals(233f, pose.x, 0f)
    }

    @Test fun moods_win_over_wandering() {
        assertEquals(Act.sleep, pet.advance(1_000, all, Mood.sleeping).act)
        assertEquals(Act.eat, pet.advance(1_050, all, Mood.eating).act)
        assertEquals(Act.hurt, pet.advance(1_100, all, Mood.sad).act)
    }

    @Test fun without_an_eating_animation_it_stands_and_chews() {
        val plain = sprite(Act.idle)
        val offsets = (0L..3L).map { pet.advance(it * 170, plain, Mood.eating).yOffset }
        assertEquals(listOf(-3f, 0f, -3f, 0f), offsets)
    }

    @Test fun it_strolls_to_the_spot_it_picked_at_a_steady_pace() {
        rolls += listOf(10, 100)  // stroll, to 150 + 100
        pet.advance(1_000, all, Mood.happy)
        val pose = pet.advance(1_100, all, Mood.happy)
        assertEquals(Act.walkR, pose.act)
        assertEquals(236f, pose.x, 0.01f)
        assertTrue(pose.loop)
    }

    @Test fun a_long_stall_does_not_teleport_it() {
        rolls += listOf(10, 0)  // stroll to the left edge
        pet.advance(1_000, all, Mood.happy)
        val pose = pet.advance(9_000, all, Mood.happy)
        assertEquals(Act.walkL, pose.act)
        assertEquals(230f, pose.x, 0.01f)
    }

    @Test fun a_gesture_plays_once() {
        rolls += listOf(40, 1)  // gesture, the second of pose/nod/breath
        val pose = pet.advance(1_000, all, Mood.happy)
        assertEquals(Act.nod, pose.act)
        assertFalse(pose.loop)
    }

    @Test fun after_a_bath_it_poses() {
        pet.advance(1_000, all, Mood.happy)
        pet.celebrate(2_000, all)
        assertEquals(Act.pose, pet.advance(2_050, all, Mood.happy).act)
    }
}
