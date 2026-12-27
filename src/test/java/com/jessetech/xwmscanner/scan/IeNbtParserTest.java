package com.jessetech.xwmscanner.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jessetech.xwmscanner.data.CoreSample;
import com.jessetech.xwmscanner.data.SurveyedVein;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

class IeNbtParserTest {
    @Test
    void parsesCoreSampleNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", 123);
        tag.putInt("z", -456);
        tag.putString("dimension", "minecraft:overworld");

        CompoundTag vein = new CompoundTag();
        vein.putString("mineral", "immersiveengineering:mineral/copper");
        vein.putDouble("percentage", 0.625);
        vein.putDouble("saturation", 0.84375);
        vein.putInt("depletion", 7);
        ListTag list = new ListTag();
        list.add(vein);
        tag.put("mineralInfo", list);

        CoreSample sample = IeNbtParser.parseCoreSample(tag, "fallback", 99L);
        assertNotNull(sample);
        assertEquals("minecraft:overworld", sample.dimensionId());
        assertEquals(123, sample.x());
        assertEquals(-456, sample.z());
        assertEquals(99L, sample.observedAt());
        assertEquals(1, sample.veins().size());
        CoreSample.SampleVein parsed = sample.veins().get(0);
        assertEquals("desc.immersiveengineering.info.mineral.copper", parsed.mineralKey());
        assertEquals(0.625, parsed.percentage());
        assertEquals(0.84375, parsed.saturation());
        assertEquals(7, parsed.depletion());
    }

    @Test
    void parsesSurveyToolsVeinCenterAndSkipsTransientEmptyEntry() {
        CompoundTag tools = new CompoundTag();
        ListTag veinData = new ListTag();

        CompoundTag valid = new CompoundTag();
        valid.putString("dimension", "minecraft:overworld");
        valid.putInt("x", 100);
        valid.putInt("z", -200);
        CompoundTag observation = new CompoundTag();
        observation.putInt("x", 140);
        observation.putInt("z", -180);
        observation.putString("hint",
                "{\"translate\":\"chat.immersiveengineering.info.survey.hint.3\",\"with\":["
                        + "{\"translate\":\"desc.immersiveengineering.info.mineral.copper\"},29,"
                        + "{\"translate\":\"chat.immersiveengineering.info.survey.direction.2\"}]}");
        ListTag observations = new ListTag();
        observations.add(observation);
        valid.put("data", observations);
        veinData.add(valid);

        CompoundTag transientEntry = new CompoundTag();
        transientEntry.putString("dimension", "minecraft:the_nether");
        transientEntry.putInt("x", 5);
        transientEntry.putInt("z", 6);
        transientEntry.put("data", new ListTag());
        veinData.add(transientEntry);
        tools.put("veinData", veinData);

        List<SurveyedVein> parsed = IeNbtParser.parseSurveyTools(tools, 42L);
        assertEquals(1, parsed.size());
        SurveyedVein vein = parsed.get(0);
        assertEquals("minecraft:overworld", vein.dimensionId());
        assertEquals(100, vein.x());
        assertEquals(-200, vein.z());
        assertEquals("desc.immersiveengineering.info.mineral.copper", vein.mineralKey());
        assertEquals(42L, vein.observedAt());
    }

    @Test
    void invalidCoreSampleIsRejected() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", 1);
        assertNull(IeNbtParser.parseCoreSample(tag, null, 1L));
        assertTrue(IeNbtParser.parseSurveyTools(new CompoundTag(), 1L).isEmpty());
        assertEquals(Tag.TAG_COMPOUND, Tag.TAG_COMPOUND);
    }
}
