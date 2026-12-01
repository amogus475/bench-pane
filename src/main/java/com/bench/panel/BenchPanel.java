package com.bench.panel;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class BenchPanel implements ClientModInitializer {
    private static final int KEY_F7 = 296; // GLFW_KEY_F7
    public static KeyMapping openKey;

    private boolean wasFly, wasSpeed, wasBright, eating;
    private int totemCooldown;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category cat = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("benchpanel", "main"));
        openKey = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.benchpanel.open", KEY_F7, cat));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick()) {
                mc.setScreenAndShow(new PanelScreen());
            }
            if (mc.player == null || mc.level == null) return;
            Player p = mc.player;

            // Полёт
            if (Modules.fly) {
                p.getAbilities().mayfly = true;
                p.getAbilities().flying = true;
                wasFly = true;
            } else if (wasFly) {
                wasFly = false;
                if (!p.isCreative() && !p.isSpectator()) {
                    p.getAbilities().flying = false;
                    p.getAbilities().mayfly = false;
                }
            }

            // Скорость
            if (Modules.speed) {
                p.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 2, false, false));
                wasSpeed = true;
            } else if (wasSpeed) {
                wasSpeed = false;
                p.removeEffect(MobEffects.SPEED);
            }

            // Яркий мир (ночное зрение)
            if (Modules.fullbright) {
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
                wasBright = true;
            } else if (wasBright) {
                wasBright = false;
                p.removeEffect(MobEffects.NIGHT_VISION);
            }

            // Без урона от падения: говорим серверу, что мы на земле
            if (Modules.noFall && !p.getAbilities().flying
                    && !p.onGround() && p.getDeltaMovement().y < -0.5
                    && mc.getConnection() != null) {
                mc.getConnection().send(
                    new ServerboundMovePlayerPacket.StatusOnly(true, p.horizontalCollision));
            }

            // ESP игроков (подсветка)
            for (Player other : mc.level.players()) {
                if (other == p) continue;
                other.setGlowingTag(Modules.esp);
            }

            // Авто-тотем
            if (totemCooldown > 0) totemCooldown--;
            if (Modules.autoTotem && totemCooldown == 0 && mc.gameMode != null
                    && !p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
                for (int i = 0; i < 36; i++) {
                    if (p.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                        int slot = i < 9 ? i + 36 : i; // слоты хотбара в меню 36..44
                        mc.gameMode.handleContainerInput(
                            p.inventoryMenu.containerId, slot, 40, ContainerInput.SWAP, p);
                        totemCooldown = 5;
                        break;
                    }
                }
            }

            // Авто-еда
            if (Modules.autoEat && p.getFoodData().getFoodLevel() < 15) {
                mc.options.keyUse.setDown(true);
                eating = true;
            } else if (eating) {
                eating = false;
                mc.options.keyUse.setDown(false);
            }

            // Нюкер: ломает блоки вокруг (радиус 4)
            if (Modules.nuker && mc.gameMode != null) {
                BlockPos base = p.blockPosition();
                int limit = p.isCreative() ? 5 : 1;
                int done = 0;
                for (BlockPos pos : BlockPos.betweenClosed(base.offset(-4, -4, -4), base.offset(4, 4, 4))) {
                    BlockState st = mc.level.getBlockState(pos);
                    if (st.isAir() || !st.getFluidState().isEmpty()) continue;
                    if (st.getDestroySpeed(mc.level, pos) < 0) continue;
                    if (p.distanceToSqr(Vec3.atCenterOf(pos)) > 16.0) continue;
                    BlockPos target = pos.immutable();
                    mc.gameMode.startDestroyBlock(target, Direction.UP);
                    mc.gameMode.continueDestroyBlock(target, Direction.UP);
                    if (++done >= limit) break;
                }
            }
        });
    }
}
