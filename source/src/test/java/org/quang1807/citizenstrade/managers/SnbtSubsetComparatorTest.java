package org.quang1807.citizenstrade.managers;

import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnbtSubsetComparatorTest {
    @Test
    void typedArraysKeepTheirKindOrderLengthAndCounts() {
        String expected = "{profile:[I;12,24,12]}";
        assertTrue(matches(expected, "{profile:[I;12,24,12],added:true}"));
        assertFalse(matches(expected, "{profile:[L;12L,24L,12L]}"));
        assertFalse(matches(expected, "{profile:[12,24,12]}"));
        assertFalse(matches(expected, "{profile:[I;12,12,24]}"));
        assertFalse(matches(expected, "{profile:[I;12,24]}"));
        assertFalse(matches(expected, "{profile:[I;12,24,12,36]}"));
        assertFalse(matches("{values:[B;]}", "{values:[]}"));
    }

    @Test
    void valueBearingListsKeepCompleteEntriesInOrder() {
        String expected = "{custom:{colors:[{shade:'blue'},{shade:'green'}]}}";
        assertTrue(matches(expected, "{custom:{colors:[{shade:'blue'},{shade:'green'}],new_tag:1}}"));
        assertFalse(matches(expected, "{custom:{colors:[{shade:'green'},{shade:'blue'}]}}"));
        assertFalse(matches(expected, "{custom:{colors:[{shade:'blue'},{shade:'green'},{shade:'red'}]}}"));
        assertFalse(matches(expected, "{custom:{colors:[{shade:'blue',opacity:1},{shade:'green'}]}}"));
        assertFalse(matches("{notes:['first','first']}", "{notes:['first','second']}"));
    }

    @Test
    void attributeModifiersAreUnorderedAndAdditiveButConsumeDistinctEntries() {
        String expected = "{AttributeModifiers:[{Amount:2.0d,Name:'first'},{Amount:2.0d,Name:'first'}]}";
        assertTrue(matches(expected, "{AttributeModifiers:[{Amount:3.0d,Name:'extra'},"
                + "{Name:'first',Amount:2.0d},{Amount:2.0d,Name:'first'}]}"));
        assertFalse(matches(expected, "{AttributeModifiers:[{Amount:3.0d,Name:'extra'},"
                + "{Amount:2.0d,Name:'first'}]}"));
        assertFalse(matches("{custom:{AttributeModifiers:[1]}}", "{custom:{AttributeModifiers:[1,2]}}"));
    }

    @Test
    void ignoresInactiveAttributesWithoutIgnoringTooltipOrOtherData() {
        assertTrue(matches("{AttributeModifiers:[{Amount:0.0d,Name:'inactive'}]}", "{}"));
        assertTrue(matches("{\"minecraft:attribute_modifiers\":{modifiers:[{amount:-0.0d}]}}", "{}"));
        String expected = "{\"minecraft:attribute_modifiers\":{modifiers:[{amount:0.0d}],show_in_tooltip:false}}";
        assertTrue(matches(expected, "{\"minecraft:attribute_modifiers\":{show_in_tooltip:false}}"));
        assertFalse(matches(expected, "{}"));
        assertFalse(matches(expected, "{\"minecraft:attribute_modifiers\":{show_in_tooltip:true}}"));
        assertFalse(matches("{AttributeModifiers:[{Amount:0d},{Amount:1.0d}]}", "{}"));
    }

    @Test
    void legacyDisplayOnlyIgnoresNameAndLore() {
        assertTrue(matches("{display:{Name:'title',Lore:['line']}}", "{}"));
        assertTrue(matches("{display:{Name:'title',color:123}}", "{display:{color:123,other:1}}"));
        assertFalse(matches("{display:{Name:'title',color:123}}", "{display:{color:456}}"));
    }

    @Test
    void unparseableDataNeverProducesASubsetMatch() {
        assertThrows(IllegalArgumentException.class, () -> matches("{unfinished:", "{}"));
    }

    private static boolean matches(String required, String player) {
        return SnbtSubsetComparator.requiredIsSubset(required, player, Collections.emptySet());
    }
}
