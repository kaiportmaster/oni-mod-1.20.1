package com.onitemple;

import com.onitemple.client.ClientState;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(OniMod.id("main"),
            () -> "1", "1"::equals, "1"::equals);

    /** Tipos de animacion y efecto. */
    public static final int TRANSFORM = 1, ROLL = 2, SLASH = 3, AIR_SLASH = 4, FURY = 5,
            IMPACT = 6, SLAM = 7, HURT = 8, SWEEP = 9, UPGRADE = 10;

    public static void init() {
        CHANNEL.messageBuilder(Use.class, 0).encoder(Use::encode).decoder(Use::decode)
                .consumerMainThread(Use::handle).add();
        CHANNEL.messageBuilder(State.class, 1).encoder(State::encode).decoder(State::decode)
                .consumerMainThread(State::handle).add();
        CHANNEL.messageBuilder(Effect.class, 2).encoder(Effect::encode).decoder(Effect::decode)
                .consumerMainThread(Effect::handle).add();
    }

    /** Efecto visible para todos los que siguen a la entidad. */
    public static void effect(Entity source, int type, double x, double y, double z, float yaw, float scale, int level) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> source),
                new Effect(type, source.getId(), x, y, z, yaw, scale, level));
    }

    public record Use(int ability, float forward, float left) {
        void encode(FriendlyByteBuf b) {
            b.writeByte(ability);
            b.writeFloat(forward);
            b.writeFloat(left);
        }

        static Use decode(FriendlyByteBuf b) {
            return new Use(b.readByte(), b.readFloat(), b.readFloat());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) Abilities.use(p, ability, forward, left);
        }
    }

    public record State(int entity, int level, int fury, int cdRoll, int cdSlash, int cdFury) {
        void encode(FriendlyByteBuf b) {
            b.writeInt(entity);
            b.writeByte(level);
            b.writeInt(fury);
            b.writeInt(cdRoll);
            b.writeInt(cdSlash);
            b.writeInt(cdFury);
        }

        static State decode(FriendlyByteBuf b) {
            return new State(b.readInt(), b.readByte(), b.readInt(), b.readInt(), b.readInt(), b.readInt());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.state(this));
        }
    }

    /** Para ROLL, yaw es la direccion del giro en el mundo. */
    public record Effect(int type, int entity, double x, double y, double z, float yaw, float scale, int level) {
        void encode(FriendlyByteBuf b) {
            b.writeByte(type);
            b.writeInt(entity);
            b.writeDouble(x);
            b.writeDouble(y);
            b.writeDouble(z);
            b.writeFloat(yaw);
            b.writeFloat(scale);
            b.writeByte(level);
        }

        static Effect decode(FriendlyByteBuf b) {
            return new Effect(b.readByte(), b.readInt(), b.readDouble(), b.readDouble(), b.readDouble(),
                    b.readFloat(), b.readFloat(), b.readByte());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.effect(this));
        }
    }
}
