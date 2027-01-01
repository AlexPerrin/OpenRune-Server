package org.rsmod.api.testing.factory.loc

import dev.openrune.types.ObjectServerType
import org.rsmod.api.testing.factory.TestCacheTypes

public class TestLocTypeFactory {
    public fun create(init: ObjectServerType.() -> Unit = {}): ObjectServerType {
        val type = ObjectServerType(id = TestCacheTypes.objects.nextId(), name = "test_loc_type")
        type.apply(init)
        TestCacheTypes.objects.registerIfSynthetic(type.id, type)
        return type
    }
}
