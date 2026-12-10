package ro.solarstudios.flowcity.content;

import ro.solarstudios.flowcity.client.ClientHooks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.FlowCity;

/** Iteme si tab-ul creativ FlowCity. */
public final class ModContent {
    private ModContent() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, FlowCity.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, FlowCity.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, FlowCity.MODID);
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, FlowCity.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FlowCity.MODID);

    /** Proprietatile implicite ale unui item FlowCity (pe 1.20.1 tab-ul creativ se umple din displayItems). */
    public static Item.Properties props() {
        return new Item.Properties();
    }

    public static final RegistryObject<Item> MDT_TABLET = ITEMS.register("mdt_tablet", MdtItem::new);
    public static final RegistryObject<Block> MED_DONARE_SCAUN = BLOCKS.register("donare_scaun", ro.solarstudios.flowcity.medical.MedicalBlock::chair);
    public static final RegistryObject<Item> MED_DONARE_SCAUN_ITEM = ITEMS.register("donare_scaun", () -> new BlockItem(MED_DONARE_SCAUN.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_PAT_SPITAL = BLOCKS.register("pat_spital", ro.solarstudios.flowcity.medical.MedicalBlock::bed);
    public static final RegistryObject<Item> MED_PAT_SPITAL_ITEM = ITEMS.register("pat_spital", () -> new BlockItem(MED_PAT_SPITAL.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_DULAP_FARMACIE = BLOCKS.register("dulap_farmacie", ro.solarstudios.flowcity.medical.MedicalBlock::cabinet);
    public static final RegistryObject<Item> MED_DULAP_FARMACIE_ITEM = ITEMS.register("dulap_farmacie", () -> new BlockItem(MED_DULAP_FARMACIE.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_PUNCT_SMURD = BLOCKS.register("punct_smurd", ro.solarstudios.flowcity.medical.MedicalBlock::emergency);
    public static final RegistryObject<Item> MED_PUNCT_SMURD_ITEM = ITEMS.register("punct_smurd", () -> new BlockItem(MED_PUNCT_SMURD.get(), new Item.Properties()));
    public static final RegistryObject<Block> W_BRAD_CRACIUN = BLOCKS.register("brad_craciun", ro.solarstudios.flowcity.winter.DecorBlock::tree);
    public static final RegistryObject<Item> W_BRAD_CRACIUN_ITEM = ITEMS.register("brad_craciun", () -> new BlockItem(W_BRAD_CRACIUN.get(), new Item.Properties()));
    public static final RegistryObject<Block> W_OM_DE_ZAPADA = BLOCKS.register("om_de_zapada", ro.solarstudios.flowcity.winter.DecorBlock::snowman);
    public static final RegistryObject<Item> W_OM_DE_ZAPADA_ITEM = ITEMS.register("om_de_zapada", () -> new BlockItem(W_OM_DE_ZAPADA.get(), new Item.Properties()));
    public static final RegistryObject<Item> W_TEA = ITEMS.register("ceai_cald", ro.solarstudios.flowcity.winter.TeaItem::new);
    public static final RegistryObject<Item> W_GIFT = ITEMS.register("cadou_iarna", ro.solarstudios.flowcity.winter.GiftItem::new);
    public static final RegistryObject<Item> FLOW_TABLET = ITEMS.register("flowcity_tablet", ro.solarstudios.flowcity.tablet.TabletItem::new);
    public static final RegistryObject<Item> FLOWPAD_CASE = ITEMS.register("flowpad_case",
        () -> new ro.solarstudios.flowcity.tablet.FlowPadAccessory("Husa pentru FlowPad. Cat o ai in inventar, tableta are rama mov."));
    public static final RegistryObject<Item> FLOWPAD_STAND = ITEMS.register("flowpad_stand",
        () -> new ro.solarstudios.flowcity.tablet.FlowPadAccessory("Stand pentru FlowPad (accesoriu, fara efect inca)."));
    public static final RegistryObject<Item> FLOWPAD_KEYBOARD = ITEMS.register("flowpad_keyboard",
        () -> new ro.solarstudios.flowcity.tablet.FlowPadAccessory("Tastatura pentru FlowPad (accesoriu, fara efect inca)."));
    public static final RegistryObject<Item> FLOWPAD_STYLUS = ITEMS.register("flowpad_stylus",
        () -> new ro.solarstudios.flowcity.tablet.FlowPadAccessory("Stylus pentru FlowPad (accesoriu, fara efect inca)."));
    public static final RegistryObject<Item> ADMIN_TABLET = ITEMS.register("admin_tablet", AdminTabletItem::new);
    public static final RegistryObject<Item> CAR_KEY = ITEMS.register("cheie_masina", ro.solarstudios.flowcity.cars.CarKeyItem::new);
    public static final RegistryObject<Block> BANCOMAT = BLOCKS.register("bancomat", AtmBlock::new);
    public static final RegistryObject<Item> BANCOMAT_ITEM = ITEMS.register("bancomat", () -> new BlockItem(BANCOMAT.get(), new Item.Properties()));
    public static final RegistryObject<Block> GPS_PATH = BLOCKS.register("gps_path", () -> new GpsBlock(GpsNetwork.PATH));
    public static final RegistryObject<Block> GPS_INTERSECTION = BLOCKS.register("gps_intersection", () -> new GpsBlock(GpsNetwork.INTERSECTION));
    public static final RegistryObject<Block> GPS_ONEWAY = BLOCKS.register("gps_oneway", () -> new GpsDirBlock(GpsNetwork.ONEWAY));
    public static final RegistryObject<Block> GPS_TWOWAY = BLOCKS.register("gps_twoway", () -> new GpsDirBlock(GpsNetwork.TWOWAY));
    public static final RegistryObject<Block> DEALER = BLOCKS.register("dealer_auto", () -> new ro.solarstudios.flowcity.cars.CarsBlock(true));
    public static final RegistryObject<Item> DEALER_ITEM = ITEMS.register("dealer_auto", () -> new BlockItem(DEALER.get(), new Item.Properties()));
    public static final RegistryObject<Block> POARTA_BLOC = BLOCKS.register("poarta_bloc", ro.solarstudios.flowcity.gates.PoartaBlock::new);
    public static final RegistryObject<Item> POARTA_BLOC_ITEM = ITEMS.register("poarta_bloc", () -> new BlockItem(POARTA_BLOC.get(), new Item.Properties()));
    public static final RegistryObject<Block> POARTA_PANOU = BLOCKS.register("poarta_panou", ro.solarstudios.flowcity.gates.PoartaPanouBlock::new);
    public static final RegistryObject<Item> POARTA_PANOU_ITEM = ITEMS.register("poarta_panou", () -> new BlockItem(POARTA_PANOU.get(), new Item.Properties()));
    public static final RegistryObject<Block> CHARGER = BLOCKS.register("incarcator_ev", ro.solarstudios.flowcity.cars.ChargerBlock::new);
    public static final RegistryObject<Item> CHARGER_ITEM = ITEMS.register("incarcator_ev", () -> new BlockItem(CHARGER.get(), new Item.Properties()));
    public static final RegistryObject<Block> WHEEL = BLOCKS.register("roata_norocului", ro.solarstudios.flowcity.wheel.WheelBlock::new);
    public static final RegistryObject<Item> WHEEL_ITEM = ITEMS.register("roata_norocului", () -> new BlockItem(WHEEL.get(), new Item.Properties()));
    public static final RegistryObject<net.minecraft.world.level.block.entity.BlockEntityType<ro.solarstudios.flowcity.wheel.WheelBlockEntity>> WHEEL_BE =
        BLOCK_ENTITIES.register("roata_norocului", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
            .of(ro.solarstudios.flowcity.wheel.WheelBlockEntity::new, WHEEL.get()).build(null));
    public static final RegistryObject<Item> PHONE = ITEMS.register("phone", PhoneItem::new);

    // Props 3D de oras (modele JSON proprii, paleta comuna props_pal.png)
    public static final RegistryObject<Block> FLOWPAY_TERMINAL = BLOCKS.register("flowpay_terminal", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{3, 0, 3.5, 13, 12, 13}, 0, "flowpay"));
    public static final RegistryObject<Item> FLOWPAY_TERMINAL_ITEM = ITEMS.register("flowpay_terminal", () -> new BlockItem(FLOWPAY_TERMINAL.get(), new Item.Properties()));
    public static final RegistryObject<Block> SEMAFOR = BLOCKS.register("semafor", ro.solarstudios.flowcity.props.SemaforBlock::new);
    public static final RegistryObject<Item> SEMAFOR_ITEM = ITEMS.register("semafor", () -> new BlockItem(SEMAFOR.get(), new Item.Properties()));
    public static final RegistryObject<Block> CON_TRAFIC = BLOCKS.register("con_trafic", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{2.5, 0, 2.5, 13.5, 13.6, 13.5}, 0, null));
    public static final RegistryObject<Item> CON_TRAFIC_ITEM = ITEMS.register("con_trafic", () -> new BlockItem(CON_TRAFIC.get(), new Item.Properties()));
    public static final RegistryObject<Block> BARIERA = BLOCKS.register("bariera_drum", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{0, 0, 5, 16, 14, 11}, 0, null));
    public static final RegistryObject<Item> BARIERA_ITEM = ITEMS.register("bariera_drum", () -> new BlockItem(BARIERA.get(), new Item.Properties()));
    public static final RegistryObject<Block> POMPA = BLOCKS.register("pompa_benzina", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{2, 0, 3, 14, 16, 13}, 0, null));
    public static final RegistryObject<Item> POMPA_ITEM = ITEMS.register("pompa_benzina", () -> new BlockItem(POMPA.get(), new Item.Properties()));

    // Medical 3D: mobilier si aparate de spital / cabinet / ambulanta
    public static final RegistryObject<Block> MED_DEFIBRILATOR_MASA = BLOCKS.register("defibrilator_masa", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{1, 0, 4, 15, 9, 12}, 2, "med:URGENTA"));
    public static final RegistryObject<Item> MED_DEFIBRILATOR_MASA_ITEM = ITEMS.register("defibrilator_masa", () -> new BlockItem(MED_DEFIBRILATOR_MASA.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_TARGA_AMBULANTA = BLOCKS.register("targa_ambulanta", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{3, 0, 1, 13, 8.4, 15}, 0, "med:SMURD"));
    public static final RegistryObject<Item> MED_TARGA_AMBULANTA_ITEM = ITEMS.register("targa_ambulanta", () -> new BlockItem(MED_TARGA_AMBULANTA.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_MONITOR_PULS = BLOCKS.register("monitor_puls", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{3, 0, 4, 13, 15.4, 12}, 3, "med:PACIENTI"));
    public static final RegistryObject<Item> MED_MONITOR_PULS_ITEM = ITEMS.register("monitor_puls", () -> new BlockItem(MED_MONITOR_PULS.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_STATIV_PERFUZIE = BLOCKS.register("stativ_perfuzie", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{2.5, 0, 2.5, 13.5, 16, 13.5}, 0, "med:DONARE"));
    public static final RegistryObject<Item> MED_STATIV_PERFUZIE_ITEM = ITEMS.register("stativ_perfuzie", () -> new BlockItem(MED_STATIV_PERFUZIE.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_SCAUN_ROTILE = BLOCKS.register("scaun_rotile", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{0.8, 0, 0.4, 15.2, 15.5, 14.6}, 0, "med:PROGRAMARI"));
    public static final RegistryObject<Item> MED_SCAUN_ROTILE_ITEM = ITEMS.register("scaun_rotile", () -> new BlockItem(MED_SCAUN_ROTILE.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_LAMPA_OPERATIE = BLOCKS.register("lampa_operatie", ro.solarstudios.flowcity.props.LampBlock::new);
    public static final RegistryObject<Item> MED_LAMPA_OPERATIE_ITEM = ITEMS.register("lampa_operatie", () -> new BlockItem(MED_LAMPA_OPERATIE.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_BIROU_MEDIC = BLOCKS.register("birou_medic", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{0, 0, 2, 16, 16, 14}, 0, "med:PACIENTI"));
    public static final RegistryObject<Item> MED_BIROU_MEDIC_ITEM = ITEMS.register("birou_medic", () -> new BlockItem(MED_BIROU_MEDIC.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_CANTAR_MEDICAL = BLOCKS.register("cantar_medical", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{3, 0, 3, 13, 15, 13}, 0, "med:PROGRAMARI"));
    public static final RegistryObject<Item> MED_CANTAR_MEDICAL_ITEM = ITEMS.register("cantar_medical", () -> new BlockItem(MED_CANTAR_MEDICAL.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_VITRINA_MEDICAMENTE = BLOCKS.register("vitrina_medicamente", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{1, 0, 3, 15, 16, 13}, 0, "med:FARMACIE"));
    public static final RegistryObject<Item> MED_VITRINA_MEDICAMENTE_ITEM = ITEMS.register("vitrina_medicamente", () -> new BlockItem(MED_VITRINA_MEDICAMENTE.get(), new Item.Properties()));
    public static final RegistryObject<Block> MED_RAFT_ANALIZE = BLOCKS.register("raft_analize", () -> new ro.solarstudios.flowcity.props.PropBlock(new double[]{1, 0, 4.5, 15, 16, 11.5}, 0, "med:CENTRU"));
    public static final RegistryObject<Item> MED_RAFT_ANALIZE_ITEM = ITEMS.register("raft_analize", () -> new BlockItem(MED_RAFT_ANALIZE.get(), new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("flowcity", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.flowcity"))
        // daca serverul nu are modul, registry-ul clientului pierde itemele FlowCity: nu crapam, folosim o iconita de rezerva
        .icon(() -> PHONE.isPresent() ? new ItemStack(PHONE.get()) : new ItemStack(Items.COMPASS))
        .displayItems((params, out) -> {
            for (RegistryObject<Item> i : ITEMS.getEntries()) {
                if (i.isPresent()) out.accept(i.get());
            }
        })
        .build());

    /**
     * Itemele profesionale FJobs (texturi proprii, pixel-art original): id + marimea stivei.
     * Functia lor e pe server (FJobs gear, eticheta PDC).
     */
    private static final String[][] JOB_ITEMS = {
        {"el_trusa", "1"},
        {"el_surubelnita", "1"},
        {"el_cleste", "1"},
        {"el_multimetru", "1"},
        {"el_cablu", "16"},
        {"el_siguranta", "24"},
        {"el_manusi", "1"},
        {"lanterna", "1"},
        {"gm_burete", "1"},
        {"gm_solutie", "16"},
        {"gm_racleta", "1"},
        {"gm_laveta", "4"},
        {"gm_ham", "1"},
        {"gm_galeata", "1"},
        {"gu_sac", "16"},
        {"gu_cleste", "1"},
        {"gu_cos", "1"},
        {"cu_colet", "16"},
        {"cu_scanner", "1"},
        {"cu_geanta", "1"},
        {"cu_documente", "16"},
        {"cu_eticheta", "32"},
        {"tx_aparat", "1"},
        {"tx_permis", "1"},
        {"au_bilet", "64"},
        {"au_card", "1"},
        {"me_trusa", "1"},
        {"me_cheie", "1"},
        {"me_ciocan", "1"},
        {"me_cric", "1"},
        {"me_piese", "16"},
        {"me_ulei", "16"},
        {"me_canistra", "1"},
        {"pe_momeala", "32"},
        {"pe_plasa", "1"},
        {"pe_lada", "1"},
        {"fe_ingrasamant", "16"},
        {"fe_lada", "1"},
        {"fe_secera", "1"},
        {"mi_geanta", "1"},
        {"co_ruleta", "1"},
        {"co_mistrie", "1"},
        {"po_geanta", "1"},
        {"po_scrisoare", "32"},
        {"po_colet_mic", "32"},
        {"ca_documente", "16"},
        {"ca_scanner", "1"},
        {"ca_chei", "1"},
        {"ma_carucior", "1"},
        {"ma_palet", "16"},
        {"vesta_reflect", "1"},
        {"manusi_lucru", "1"}
    };

    /** Itemele de echipament cu functie reala (framework-ul de pe server: serial unic in PDC). Fiecare e unic, deci nu se stivuieste. */
    private static final String[] EQUIPMENT = {
        "catuse", "scanner_amprente", "proba_amprenta", "bodycam", "radio", "geanta_medicala", "defibrilator",
        "scanner_diagnoza", "trusa_reparatii", "piesa_auto", "camera_foto", "fotografie",
        "telecomanda_casa", "telecomanda_garaj", "telecomanda_industriala", "telecomanda_bariera", "telecomanda_comerciala", "telecomanda_universala",
        "card_acces", "panou_poarta"
    };

    static {
        for (String id : EQUIPMENT) ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1)));
        for (String[] ji : JOB_ITEMS) {
            final int stack = Integer.parseInt(ji[1]);
            ITEMS.register(ji[0], () -> new Item(props().stacksTo(stack)));
        }
        ITEMS.register("harta", MapItem::new);
        ITEMS.register("gps_wrench", GpsWrench::new);
        for (String b : new String[] {"gps_path", "gps_intersection", "gps_oneway", "gps_twoway"})
            ITEMS.register(b, () -> new BlockItem(ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(FlowCity.MODID, b)), new Item.Properties()));
        for (int i = 1; i <= 5; i++) ITEMS.register("phone" + i, PhoneItem::new);
        for (ro.solarstudios.flowcity.phone.PhoneModel pm : ro.solarstudios.flowcity.phone.PhoneModel.values()) ITEMS.register(pm.id, () -> new PhoneItem(pm));
        ITEMS.register("sim_card", () -> new Item(new Item.Properties().stacksTo(16)));
        for (int i = 1; i <= 5; i++) ITEMS.register("cardbancar" + i, () -> new Item(new Item.Properties().stacksTo(1)));
        for (int n : new int[] {1, 5, 10, 20, 50, 100, 200, 500}) ITEMS.register(n + "_lei", () -> new Item(new Item.Properties()));
    }

    public static void register() {
        BLOCKS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ENTITIES.register(FMLJavaModLoadingContext.get().getModEventBus());
        BLOCK_ENTITIES.register(FMLJavaModLoadingContext.get().getModEventBus());
        TABS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
