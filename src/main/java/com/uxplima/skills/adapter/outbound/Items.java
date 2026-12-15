package com.uxplima.skills.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalInt;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.skills.domain.source.ItemView;
import com.uxplima.uxmlib.content.ContentNames;
import org.jspecify.annotations.Nullable;

public final class Items {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private Items() {}

    public static ItemView view(@Nullable ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return ItemView.nothing();
        }
        String material = ContentNames.upperOf(stack);
        if (!stack.hasItemMeta()) {
            return ItemView.of(material);
        }
        ItemMeta meta = stack.getItemMeta();
        return new ItemView(material, nameOf(meta), loreOf(meta), modelOf(meta), potionOf(meta));
    }

    private static String nameOf(ItemMeta meta) {
        if (!meta.hasDisplayName()) {
            return "";
        }
        Component name = meta.displayName();
        return name == null ? "" : PLAIN.serialize(name);
    }

    private static List<String> loreOf(ItemMeta meta) {
        List<Component> lines = meta.lore();
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }
        List<String> plain = new ArrayList<>(lines.size());
        for (Component line : lines) {
            plain.add(PLAIN.serialize(line));
        }
        return List.copyOf(plain);
    }

    private static OptionalInt modelOf(ItemMeta meta) {
        if (!meta.hasCustomModelDataComponent()) {
            return OptionalInt.empty();
        }
        List<Float> floats = meta.getCustomModelDataComponent().getFloats();
        return floats.isEmpty() ? OptionalInt.empty() : OptionalInt.of(Math.round(floats.get(0)));
    }

    private static String potionOf(ItemMeta meta) {
        if (!(meta instanceof PotionMeta potion)) {
            return "";
        }
        var type = potion.getBasePotionType();
        return type == null ? "" : type.name().toUpperCase(Locale.ROOT);
    }

    public static String materialOf(@Nullable ItemStack stack) {
        Objects.requireNonNullElse(stack, ItemStack.empty());
        return stack == null ? "AIR" : ContentNames.upperOf(stack);
    }
}
