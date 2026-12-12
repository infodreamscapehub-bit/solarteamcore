package ro.solarstudios.flowcity.egk.utility.medical;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import ro.solarstudios.flowcity.egk.core.client.medical.MedicalInsuranceClientAccess;
import ro.solarstudios.flowcity.egk.core.item.WalletItem;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import org.jetbrains.annotations.Nullable;

public class MedicalInsuranceItem
extends Item {
    public static final int VALIDITY_DAYS = 30;
    public static final int APPLICATION_FEE_LEI = 500;
    public static final ZoneId ZONE = MedicalRoster.ZONE;
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    public static final String TAG_ACTIVATED = "Activated";
    public static final String TAG_HAS_DATA = "HasData";
    public static final String TAG_OWNER_UUID = "OwnerUUID";
    public static final String TAG_OWNER_NAME = "OwnerName";
    public static final String TAG_PLAYER_USERNAME = "PlayerUsername";
    public static final String TAG_LAST_NAME = "LastName";
    public static final String TAG_FIRST_NAME = "FirstName";
    public static final String TAG_CNP = "CNP";
    public static final String TAG_GENDER = "Gender";
    public static final String TAG_BIRTH_DATE = "BirthDate";
    public static final String TAG_ADDRESS = "Address";
    public static final String TAG_BLOOD_GROUP = "BloodGroup";
    public static final String TAG_SERIES = "Series";
    public static final String TAG_DOC_NUMBER = "DocNumber";
    public static final String TAG_AUTHORITY = "PolicyAuthority";
    public static final String TAG_HAS_ID_PHOTO = "HasIdPhoto";
    public static final String TAG_ID_PHOTO_CAPTURED_AT = "IdPhotoCapturedAt";
    public static final String TAG_ISSUE_DATE = "IssueDate";
    public static final String TAG_EXPIRY_DATE = "ExpiryDate";

    public MedicalInsuranceItem(Item.Properties properties) {
        super(properties);
    }

    public static LocalDate currentDate() {
        return LocalDate.now(ZONE);
    }

    public static LocalDate computeExpiryDate(@Nullable LocalDate issueDate) {
        LocalDate base = issueDate != null ? issueDate : MedicalInsuranceItem.currentDate();
        return base.plusDays(30L);
    }

    @Nullable
    public static LocalDate parseDateOrNull(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim(), DATE_FORMATTER);
        }
        catch (Exception ignored) {
            return null;
        }
    }

    public static boolean isActivated(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof MedicalInsuranceItem)) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_ACTIVATED);
    }

    public static boolean activateIfNeeded(@Nullable ItemStack stack, @Nullable Player player, @Nullable LocalDate today) {
        if (player == null) {
            return false;
        }
        String profileName = player.getGameProfile() != null ? player.getGameProfile().getName() : "";
        return MedicalInsuranceItem.activateIfNeeded(stack, player.getUUID(), profileName, today);
    }

    public static boolean activateIfNeeded(@Nullable ItemStack stack, @Nullable UUID ownerUuid, @Nullable String ownerName, @Nullable LocalDate today) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof MedicalInsuranceItem) || ownerUuid == null) {
            return false;
        }
        LocalDate ref = today != null ? today : MedicalInsuranceItem.currentDate();
        String safeName = ownerName != null ? ownerName : "";
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.getBoolean(TAG_ACTIVATED)) {
            if (tag.hasUUID(TAG_OWNER_UUID) && !ownerUuid.equals(tag.getUUID(TAG_OWNER_UUID))) {
                return false;
            }
            LocalDate expiry = MedicalInsuranceItem.computeExpiryDate(ref);
            tag.putBoolean(TAG_ACTIVATED, true);
            if (!tag.hasUUID(TAG_OWNER_UUID)) {
                tag.putUUID(TAG_OWNER_UUID, ownerUuid);
            }
            if (tag.getString(TAG_OWNER_NAME).isEmpty() && !safeName.isEmpty()) {
                tag.putString(TAG_OWNER_NAME, safeName);
            }
            if (tag.getString(TAG_PLAYER_USERNAME).isEmpty() && !safeName.isEmpty()) {
                tag.putString(TAG_PLAYER_USERNAME, safeName);
            }
            tag.putString(TAG_ISSUE_DATE, ref.format(DATE_FORMATTER));
            tag.putString(TAG_EXPIRY_DATE, expiry.format(DATE_FORMATTER));
            return true;
        }
        if (MedicalInsuranceItem.isOwnedBy(stack, ownerUuid) && !safeName.isEmpty()) {
            boolean updated = false;
            if (!tag.getBoolean(TAG_HAS_DATA) && !safeName.equals(tag.getString(TAG_OWNER_NAME))) {
                tag.putString(TAG_OWNER_NAME, safeName);
                updated = true;
            }
            if (!safeName.equals(tag.getString(TAG_PLAYER_USERNAME))) {
                tag.putString(TAG_PLAYER_USERNAME, safeName);
                updated = true;
            }
            return updated;
        }
        return false;
    }

    public static boolean activateIfNeeded(@Nullable ItemStack stack, @Nullable Player player) {
        return MedicalInsuranceItem.activateIfNeeded(stack, player, MedicalInsuranceItem.currentDate());
    }

    public static boolean isOwnedBy(@Nullable ItemStack stack, @Nullable UUID playerUuid) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof MedicalInsuranceItem)) {
            return false;
        }
        if (playerUuid == null) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.getBoolean(TAG_ACTIVATED) || !tag.hasUUID(TAG_OWNER_UUID)) {
            return false;
        }
        return playerUuid.equals(tag.getUUID(TAG_OWNER_UUID));
    }

    @Nullable
    public static LocalDate resolveExpiryDate(@Nullable ItemStack stack) {
        if (!MedicalInsuranceItem.isActivated(stack)) {
            return null;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return null;
        }
        LocalDate issue = MedicalInsuranceItem.parseDateOrNull(tag.getString(TAG_ISSUE_DATE));
        LocalDate expiry = MedicalInsuranceItem.parseDateOrNull(tag.getString(TAG_EXPIRY_DATE));
        if (issue != null) {
            LocalDate maxAllowed = MedicalInsuranceItem.computeExpiryDate(issue);
            if (expiry != null && !expiry.isAfter(maxAllowed)) {
                return expiry;
            }
            return maxAllowed;
        }
        return expiry;
    }

    public static boolean isExpired(@Nullable ItemStack stack, @Nullable LocalDate today) {
        if (!MedicalInsuranceItem.isActivated(stack)) {
            return false;
        }
        LocalDate expiry = MedicalInsuranceItem.resolveExpiryDate(stack);
        if (expiry == null) {
            return true;
        }
        LocalDate ref = today != null ? today : MedicalInsuranceItem.currentDate();
        return !ref.isBefore(expiry);
    }

    public static boolean isExpired(@Nullable ItemStack stack) {
        return MedicalInsuranceItem.isExpired(stack, MedicalInsuranceItem.currentDate());
    }

    public static long daysRemaining(@Nullable ItemStack stack, @Nullable LocalDate today) {
        LocalDate expiry = MedicalInsuranceItem.resolveExpiryDate(stack);
        if (expiry == null) {
            return 0L;
        }
        LocalDate ref = today != null ? today : MedicalInsuranceItem.currentDate();
        return Math.max(0L, ChronoUnit.DAYS.between(ref, expiry));
    }

    public static boolean isValidFor(@Nullable ItemStack stack, @Nullable UUID playerUuid, @Nullable LocalDate today) {
        return MedicalInsuranceItem.isActivated(stack) && MedicalInsuranceItem.isOwnedBy(stack, playerUuid) && !MedicalInsuranceItem.isExpired(stack, today);
    }

    public static boolean isValidFor(@Nullable ItemStack stack, @Nullable UUID playerUuid) {
        return MedicalInsuranceItem.isValidFor(stack, playerUuid, MedicalInsuranceItem.currentDate());
    }

    public static ItemStack createIssuedStack(Item insuranceItem, Player owner, @Nullable LocalDate today) {
        ItemStack stack = new ItemStack((ItemLike)insuranceItem);
        MedicalInsuranceItem.activateIfNeeded(stack, owner, today);
        return stack;
    }

    public static int removeExpiredInsuranceCards(@Nullable Player player, @Nullable LocalDate today) {
        if (player == null || player.getInventory() == null) {
            return 0;
        }
        LocalDate ref = today != null ? today : MedicalInsuranceItem.currentDate();
        Inventory inv = player.getInventory();
        int removed = 0;
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof MedicalInsuranceItem) {
                if (!MedicalInsuranceItem.isExpired(st, ref)) continue;
                inv.setItem(i, ItemStack.EMPTY);
                ++removed;
                continue;
            }
            if (!WalletItem.isWallet(st)) continue;
            removed += WalletItem.purgeMatchingItemsFromWallet(player, st, 0, 15, card -> card.getItem() instanceof MedicalInsuranceItem && MedicalInsuranceItem.isExpired(card, ref));
        }
        return removed;
    }

    public static InsuranceCheckResult inspectPlayerInsurance(@Nullable Player player, @Nullable LocalDate today) {
        if (player == null || player.getInventory() == null) {
            return InsuranceCheckResult.MISSING;
        }
        LocalDate ref = today != null ? today : MedicalInsuranceItem.currentDate();
        Inventory inv = player.getInventory();
        InsuranceCheckResult bestFallback = InsuranceCheckResult.MISSING;
        long maxPhotoAt = 0L;
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof MedicalInsuranceItem) {
                maxPhotoAt = Math.max(maxPhotoAt, MedicalInsuranceItem.readCapturedAt(st));
                InsuranceCheckResult res = MedicalInsuranceItem.evaluateStack(st, player.getUUID(), ref, false, maxPhotoAt);
                if (res.valid()) {
                    return res;
                }
                bestFallback = MedicalInsuranceItem.pickBetterFallback(bestFallback, res);
                continue;
            }
            if (!WalletItem.isWallet(st)) continue;
            InsuranceCheckResult[] validHit = new InsuranceCheckResult[]{null};
            InsuranceCheckResult[] fallbackHit = new InsuranceCheckResult[]{bestFallback};
            long[] photoAtHolder = new long[]{maxPhotoAt};
            WalletItem.forEachItemInWallet(player, st, 0, 15, card -> {
                if (validHit[0] != null) {
                    return;
                }
                if (card.getItem() instanceof MedicalInsuranceItem) {
                    photoAtHolder[0] = Math.max(photoAtHolder[0], MedicalInsuranceItem.readCapturedAt(card));
                    InsuranceCheckResult res = MedicalInsuranceItem.evaluateStack(card, player.getUUID(), ref, true, photoAtHolder[0]);
                    if (res.valid()) {
                        validHit[0] = res;
                    } else {
                        fallbackHit[0] = MedicalInsuranceItem.pickBetterFallback(fallbackHit[0], res);
                    }
                }
            });
            maxPhotoAt = photoAtHolder[0];
            if (validHit[0] != null) {
                return validHit[0];
            }
            bestFallback = fallbackHit[0];
        }
        return new InsuranceCheckResult(bestFallback.found(), bestFallback.valid(), bestFallback.expired(), bestFallback.wrongOwner(), bestFallback.ownerName(), bestFallback.issueDate(), bestFallback.expiryDate(), bestFallback.daysRemaining(), bestFallback.inWallet(), maxPhotoAt);
    }

    private static long readCapturedAt(ItemStack stack) {
        if (stack == null || !stack.hasTag()) {
            return 0L;
        }
        return stack.getTag().getLong(TAG_ID_PHOTO_CAPTURED_AT);
    }

    public static boolean hasValidInsurance(@Nullable Player player) {
        return MedicalInsuranceItem.inspectPlayerInsurance(player, MedicalInsuranceItem.currentDate()).valid();
    }

    private static InsuranceCheckResult evaluateStack(ItemStack stack, UUID holderUuid, LocalDate ref, boolean inWallet, long maxPhotoAt) {
        if (!MedicalInsuranceItem.isActivated(stack)) {
            return new InsuranceCheckResult(true, false, false, false, "", "", "", 0L, inWallet, maxPhotoAt);
        }
        CompoundTag tag = stack.getTag();
        String ownerName = tag != null ? tag.getString(TAG_OWNER_NAME) : "";
        String issue = tag != null ? tag.getString(TAG_ISSUE_DATE) : "";
        LocalDate expiryDate = MedicalInsuranceItem.resolveExpiryDate(stack);
        String expiry = expiryDate != null ? expiryDate.format(DATE_FORMATTER) : (tag != null ? tag.getString(TAG_EXPIRY_DATE) : "");
        boolean owned = MedicalInsuranceItem.isOwnedBy(stack, holderUuid);
        boolean expired = MedicalInsuranceItem.isExpired(stack, ref);
        long daysLeft = expired ? 0L : MedicalInsuranceItem.daysRemaining(stack, ref);
        boolean valid = owned && !expired;
        return new InsuranceCheckResult(true, valid, expired, !owned, ownerName, issue, expiry, daysLeft, inWallet, maxPhotoAt);
    }

    private static InsuranceCheckResult pickBetterFallback(InsuranceCheckResult current, InsuranceCheckResult candidate) {
        if (!current.found()) {
            return candidate;
        }
        if (!candidate.found()) {
            return current;
        }
        if (current.wrongOwner() && !candidate.wrongOwner()) {
            return candidate;
        }
        if (current.expired() && !candidate.expired() && !candidate.wrongOwner()) {
            return candidate;
        }
        return current;
    }

    public Component getName(ItemStack stack) {
        return Component.translatable((String)this.getDescriptionId(stack)).withStyle(ChatFormatting.AQUA);
    }

    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide && entity instanceof Player) {
            Player player = (Player)entity;
            MedicalInsuranceItem.activateIfNeeded(stack, player, MedicalInsuranceItem.currentDate());
        }
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            CompoundTag tag = stack.getTag();
            if (tag != null && (tag.getBoolean(TAG_HAS_DATA) || tag.getBoolean(TAG_ACTIVATED))) {
                DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> MedicalInsuranceClientAccess.openViewScreen(stack));
            }
            return InteractionResultHolder.sidedSuccess(stack, (boolean)true);
        }
        if (player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            MedicalInsuranceItem.activateIfNeeded(stack, (Player)serverPlayer, MedicalInsuranceItem.currentDate());
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.getBoolean(TAG_HAS_DATA) && !tag.getBoolean(TAG_ACTIVATED)) {
                serverPlayer.displayClientMessage((Component)Component.literal((String)"\u00a7e[Asigurare Medicala] Card necompletat. Mergi la laptopul de buletine (500 Lei)."), true);
                return InteractionResultHolder.sidedSuccess(stack, (boolean)false);
            }
            if (!MedicalInsuranceItem.isOwnedBy(stack, serverPlayer.getUUID())) {
                String ownerName = tag.getString(TAG_OWNER_NAME);
                serverPlayer.displayClientMessage((Component)Component.literal((String)("\u00a7c[Asigurare Medicala] Acest card apartine titularului \u00a7f" + (ownerName.isEmpty() ? "Necunoscut" : ownerName) + " \u00a7c(netransferabil).")), true);
                level.playSound(null, serverPlayer.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.7f, 1.0f);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, (boolean)false);
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.literal((String)"Obiect special").withStyle(ChatFormatting.GRAY));
        tooltip.add((Component)Component.literal((String)"Permite accesul la servicii medicale decontate.").withStyle(ChatFormatting.WHITE));
        CompoundTag tag = stack.getTag();
        if (tag != null && (tag.getBoolean(TAG_ACTIVATED) || tag.getBoolean(TAG_HAS_DATA))) {
            String blood;
            boolean activated = tag.getBoolean(TAG_ACTIVATED);
            String series = tag.getString(TAG_SERIES);
            String docNum = tag.getString(TAG_DOC_NUMBER);
            if (!series.isEmpty() && !docNum.isEmpty()) {
                tooltip.add((Component)Component.literal((String)("Seria " + series + " Nr. " + docNum)).withStyle(ChatFormatting.YELLOW));
            }
            String ownerName = tag.getString(TAG_OWNER_NAME);
            tooltip.add((Component)Component.literal((String)"Titular: ").withStyle(ChatFormatting.GRAY).append((Component)Component.literal((String)(ownerName.isEmpty() ? "Necunoscut" : ownerName)).withStyle(ChatFormatting.WHITE)));
            String cnp = tag.getString(TAG_CNP);
            if (!cnp.isEmpty()) {
                tooltip.add((Component)Component.literal((String)"CNP: ").withStyle(ChatFormatting.GRAY).append((Component)Component.literal((String)cnp).withStyle(ChatFormatting.AQUA)));
            }
            if (!(blood = tag.getString(TAG_BLOOD_GROUP)).isEmpty()) {
                tooltip.add((Component)Component.literal((String)"Grupa sanguina: ").withStyle(ChatFormatting.GRAY).append((Component)Component.literal((String)blood).withStyle(ChatFormatting.RED)));
            }
            if (activated) {
                LocalDate today = MedicalInsuranceItem.currentDate();
                String issue = tag.getString(TAG_ISSUE_DATE);
                LocalDate expiryDate = MedicalInsuranceItem.resolveExpiryDate(stack);
                String expiry = expiryDate != null ? expiryDate.format(DATE_FORMATTER) : tag.getString(TAG_EXPIRY_DATE);
                boolean expired = MedicalInsuranceItem.isExpired(stack, today);
                long daysLeft = expired ? 0L : MedicalInsuranceItem.daysRemaining(stack, today);
                tooltip.add((Component)Component.literal((String)"Valabilitate: ").withStyle(ChatFormatting.GRAY).append((Component)Component.literal((String)issue).withStyle(ChatFormatting.YELLOW)).append((Component)Component.literal((String)" - ").withStyle(ChatFormatting.GRAY)).append((Component)Component.literal((String)expiry).withStyle(expired ? ChatFormatting.RED : ChatFormatting.GREEN)));
                if (expired) {
                    tooltip.add((Component)Component.literal((String)"[EXPIRAT] Asigurarea medicala a expirat!").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}));
                } else if (daysLeft <= 3L) {
                    Object daysText = daysLeft == 1L ? "1 zi" : daysLeft + " zile";
                    tooltip.add((Component)Component.literal((String)("[ATENTIE] Expira in " + (String)daysText + "!")).withStyle(ChatFormatting.YELLOW));
                } else {
                    tooltip.add((Component)Component.literal((String)"[VALID] ").withStyle(ChatFormatting.GREEN).append((Component)Component.literal((String)("Valabila inca " + daysLeft + " zile")).withStyle(ChatFormatting.GRAY)));
                }
            } else {
                tooltip.add((Component)Component.literal((String)"[NEACTIVATA] ").withStyle(ChatFormatting.YELLOW).append((Component)Component.literal((String)"Valabila 30 zile de la ridicarea in inventar.").withStyle(ChatFormatting.GRAY)));
            }
        } else {
            tooltip.add((Component)Component.literal((String)"[NEACTIVATA] ").withStyle(ChatFormatting.YELLOW).append((Component)Component.literal((String)"Valabila 30 zile de la intrarea in inventar.").withStyle(ChatFormatting.GRAY)));
        }
        tooltip.add((Component)Component.literal((String)"Click Dreapta pentru inspectie completa Fata / Verso").withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    public record InsuranceCheckResult(boolean found, boolean valid, boolean expired, boolean wrongOwner, String ownerName, String issueDate, String expiryDate, long daysRemaining, boolean inWallet, long maxPhotoCapturedAtMs) {
        public static final InsuranceCheckResult MISSING = new InsuranceCheckResult(false, false, false, false, "", "", "", 0L, false, 0L);
    }
}
