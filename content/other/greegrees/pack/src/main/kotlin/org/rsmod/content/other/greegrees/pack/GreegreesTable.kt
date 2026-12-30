package org.rsmod.content.other.greegrees.pack

import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType

object GreegreesTable {
    const val OBJ = 0
    const val NPC = 1
    const val READY = 2
    const val WALK = 3
    const val RUN = 4
    const val INTO_MONKEY = 5
    const val INTO_HUMAN = 6

    fun greegrees() =
        dbTable("dbtable.greegrees", serverOnly = true) {
            column("obj", OBJ, VarType.OBJ)
            column("npc", NPC, VarType.NPC)
            column("ready", READY, VarType.SEQ)
            column("walk", WALK, VarType.SEQ)
            column("run", RUN, VarType.SEQ)
            column("into_monkey", INTO_MONKEY, VarType.SYNTH)
            column("into_human", INTO_HUMAN, VarType.SYNTH)

            row("dbrow.greegree_small_ninja") {
                columnRSCM(OBJ, "obj.mm_monkey_greegree_for_small_ninja_monkey")
                columnRSCM(NPC, "npc.mm_transmogrification_small_ninja_monkey")
                columnRSCM(READY, "seq.m_monkey_ready")
                columnRSCM(WALK, "seq.m_monkey_walk")
                columnRSCM(RUN, "seq.m_monkey_run")
                columnRSCM(INTO_MONKEY, "synth.human_into_smallmonkey")
                columnRSCM(INTO_HUMAN, "synth.smallmonkey_into_human")
            }
            // UNVERIFIED: the medium ninja's run and sounds (the small ninja's)
            row("dbrow.greegree_medium_ninja") {
                columnRSCM(OBJ, "obj.mm_monkey_greegree_for_medium_ninja_monkey")
                columnRSCM(NPC, "npc.mm_transmogrification_medium_ninja_monkey")
                columnRSCM(READY, "seq.m_monkey_ready")
                columnRSCM(WALK, "seq.m_monkey_walk")
                columnRSCM(RUN, "seq.m_monkey_run")
                columnRSCM(INTO_MONKEY, "synth.human_into_smallmonkey")
                columnRSCM(INTO_HUMAN, "synth.smallmonkey_into_human")
            }
            row("dbrow.greegree_gorilla") {
                columnRSCM(OBJ, "obj.mm_monkey_greegree_for_normal_gorilla")
                columnRSCM(NPC, "npc.mm_transmogrification_normal_gorilla")
                columnRSCM(READY, "seq.m_gorilla_ready")
                columnRSCM(WALK, "seq.m_gorilla_walk")
                columnRSCM(RUN, "seq.m_gorilla_run")
                columnRSCM(INTO_MONKEY, "synth.human_into_gorilla")
                columnRSCM(INTO_HUMAN, "synth.gorilla_into_human")
            }
            // UNVERIFIED: the bearded and ancient gorillas' run and sounds (the gorilla's)
            row("dbrow.greegree_bearded_gorilla") {
                columnRSCM(OBJ, "obj.mm_monkey_greegree_for_bearded_gorilla")
                columnRSCM(NPC, "npc.mm_transmogrification_bearded_gorilla")
                columnRSCM(READY, "seq.m_gorilla_ready")
                columnRSCM(WALK, "seq.m_gorilla_walk")
                columnRSCM(RUN, "seq.m_gorilla_run")
                columnRSCM(INTO_MONKEY, "synth.human_into_gorilla")
                columnRSCM(INTO_HUMAN, "synth.gorilla_into_human")
            }
            row("dbrow.greegree_ancient_gorilla") {
                columnRSCM(OBJ, "obj.mm_monkey_greegree_for_ancient_monkey_skull")
                columnRSCM(NPC, "npc.mm_transmogrification_ancient_monkey")
                columnRSCM(READY, "seq.m_gorilla_ready")
                columnRSCM(WALK, "seq.m_gorilla_walk")
                columnRSCM(RUN, "seq.m_gorilla_run")
                columnRSCM(INTO_MONKEY, "synth.human_into_gorilla")
                columnRSCM(INTO_HUMAN, "synth.gorilla_into_human")
            }
            // UNVERIFIED: the small zombie's sounds (the large zombie's)
            row("dbrow.greegree_small_zombie") {
                columnRSCM(OBJ, "obj.mm_monkey_greegree_for_small_zombie_monkey")
                columnRSCM(NPC, "npc.mm_transmogrification_small_zombie_monkey")
                columnRSCM(READY, "seq.m_monkey_ready")
                columnRSCM(WALK, "seq.m_zombie_walk")
                columnRSCM(INTO_MONKEY, "synth.human_into_zombiemonkey")
                columnRSCM(INTO_HUMAN, "synth.zombiemonkey_into_human")
            }
            row("dbrow.greegree_large_zombie") {
                columnRSCM(OBJ, "obj.mm_monkey_greegree_for_large_zombie_monkey")
                columnRSCM(NPC, "npc.mm_transmogrification_large_zombie_monkey")
                columnRSCM(READY, "seq.m_monkey_ready")
                columnRSCM(WALK, "seq.m_zombie_walk")
                columnRSCM(INTO_MONKEY, "synth.human_into_zombiemonkey")
                columnRSCM(INTO_HUMAN, "synth.zombiemonkey_into_human")
            }
            row("dbrow.greegree_karamjan") {
                columnRSCM(OBJ, "obj.mm_monkey_greegree_for_normal_monkey")
                columnRSCM(NPC, "npc.mm_transmogrification_normal_monkey")
                columnRSCM(READY, "seq.monkey_ready")
                columnRSCM(WALK, "seq.monkey_walk")
                columnRSCM(RUN, "seq.m_normalmonkey_run")
                columnRSCM(INTO_MONKEY, "synth.human_into_monkey")
                columnRSCM(INTO_HUMAN, "synth.monkey_into_human")
            }
            // UNVERIFIED: Kruk's npc, run and sounds (his npc out of combat, a ninja's run and sounds)
            row("dbrow.greegree_kruk") {
                columnRSCM(OBJ, "obj.mm2_kruk_greegree")
                columnRSCM(NPC, "npc.mm2_kruk_noncombat")
                columnRSCM(READY, "seq.m_monkey_ready")
                columnRSCM(WALK, "seq.m_monkey_dh_walk")
                columnRSCM(RUN, "seq.m_monkey_run")
                columnRSCM(INTO_MONKEY, "synth.human_into_smallmonkey")
                columnRSCM(INTO_HUMAN, "synth.smallmonkey_into_human")
            }
        }
}
