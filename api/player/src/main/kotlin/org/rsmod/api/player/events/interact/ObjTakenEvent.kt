package org.rsmod.api.player.events.interact

import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.events.SuspendEvent
import org.rsmod.game.obj.Obj

public class ObjTakenEvent(public val obj: Obj) : SuspendEvent<ProtectedAccess> {
    override val id: Long = obj.type.toLong()
}
