package vn.daugia;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class DauGiaMod implements ClientModInitializer {
    static final Auction AUCTION = new Auction();
    private boolean openScreen;

    static void say(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.literal("§6[DauGia] §f" + text), false);
    }

    static void finish() {
        if (!AUCTION.running) return;
        AUCTION.running = false;
        say(AUCTION.leader == null ? "Phiên kết thúc, không có người thắng."
                : "Phiên kết thúc! " + AUCTION.leader + " thắng " + AUCTION.item + " với $" + Auction.fmt(AUCTION.best));
        // Liệt kê để bạn hoàn tiền thủ công
        AUCTION.totals.forEach((name, total) -> say(" - " + name + ": $" + Auction.fmt(total)));
    }

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("daugia")
                        .executes(c -> { openScreen = true; return 1; })));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return; // tránh cộng hai lần dòng "Nhận $..." trên thanh máu
            var p = Auction.parse(message.getString());
            if (p != null && AUCTION.pay(p, System.currentTimeMillis()))
                say("§aDẫn đầu: " + AUCTION.leader + " - $" + Auction.fmt(AUCTION.best));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openScreen) { openScreen = false; client.setScreen(new DauGiaScreen()); }
            if (!AUCTION.running) return;
            long now = System.currentTimeMillis();
            if (now >= AUCTION.endAt) { finish(); return; }
            // Đồng hồ đếm ngược phía trên thanh máu
            if (client.player != null) {
                long s = AUCTION.secondsLeft(now);
                String time = String.format("%d:%02d", s / 60, s % 60);
                String top = AUCTION.leader == null ? "chưa có giá" : AUCTION.leader + " $" + Auction.fmt(AUCTION.best);
                client.player.displayClientMessage(Component.literal(
                        (s <= 10 ? "§c" : "§e") + "⏱ " + time + " §f| " + top), true);
            }
        });
    }
}
