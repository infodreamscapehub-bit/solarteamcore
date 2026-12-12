package ro.solarstudios.flowcity.egk.jobs.core.logic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.model.Job;

public class JobConfigManager {
    private static final List<Job> CACHED_JOBS = new CopyOnWriteArrayList<Job>();

    public static void load() {
        ((CompletableFuture)((CompletableFuture)JobDatabase.loadJobsConfig().thenAccept(list -> {
            CACHED_JOBS.clear();
            if (list.isEmpty()) {
                EJobs.LOGGER.info("No job configurations found in DB. Populating default jobs...");
                JobConfigManager.populateDefaults();
            } else {
                CACHED_JOBS.addAll((Collection<Job>)list);
                CACHED_JOBS.removeIf(j -> {
                    if ("furt_eoliene".equalsIgnoreCase(j.id)) {
                        JobDatabase.deleteJobConfig(j.id);
                        EJobs.LOGGER.info("Purged obsolete duplicate job from cache and DB: " + j.id);
                        return true;
                    }
                    return false;
                });
                EJobs.LOGGER.info("Loaded " + CACHED_JOBS.size() + " job configurations from database.");
                for (Job j2 : CACHED_JOBS) {
                    EJobs.LOGGER.info("JOB DIAGNOSTIC: id=" + j2.id + " icon=" + j2.icon);
                }
                boolean seededAny = false;
                boolean migrated = false;
                for (Job defJob : JobConfigManager.getDefaultJobs()) {
                    boolean found = false;
                    for (Job loadedJob : CACHED_JOBS) {
                        String cleanTitle;
                        if (!loadedJob.id.equals(defJob.id)) continue;
                        found = true;
                        String oldIcon = loadedJob.icon;
                        boolean changed = false;
                        if (oldIcon != null && !oldIcon.equals(defJob.icon) && oldIcon.length() <= 36 && (defJob.icon.startsWith(oldIcon) || oldIcon.length() > 15 && defJob.icon.startsWith(oldIcon.substring(0, oldIcon.length() - 2)))) {
                            loadedJob.icon = defJob.icon;
                            changed = true;
                            EJobs.LOGGER.info("Repaired truncated icon path for job: " + loadedJob.id + " (from '" + oldIcon + "' to '" + loadedJob.icon + "')");
                        }
                        if ("fermier".equals(loadedJob.id) && ("\ud83c\udf3e".equals(oldIcon) || "egk:textures/item/food/y_corn.png".equals(oldIcon))) {
                            loadedJob.icon = "egk:textures/item/icons/tractor.png";
                            changed = true;
                        } else if ("courier".equals(loadedJob.id) && ("\ud83d\udce6".equals(oldIcon) || "egk:textures/item/icons/slot_133.png".equals(oldIcon))) {
                            loadedJob.icon = "egk:textures/item/icons/package.png";
                            changed = true;
                        } else if ("pizzachef".equals(loadedJob.id) && ("\ud83c\udf55".equals(oldIcon) || "ejobs:textures/block/pizza_bag_sides.png".equals(oldIcon))) {
                            loadedJob.icon = "egk:textures/item/icons/pizza_delivery.png";
                            changed = true;
                        } else if ("electrician".equals(loadedJob.id) && ("\u26a1".equals(oldIcon) || "ejobs:textures/item/cpu.png".equals(oldIcon))) {
                            loadedJob.icon = "egk:textures/item/icons/cpu.png";
                            changed = true;
                        } else if ("tirist".equals(loadedJob.id) && "\ud83d\ude9a".equals(oldIcon)) {
                            loadedJob.icon = "egk:textures/item/icons/truck.png";
                            changed = true;
                        } else if ("miner".equals(loadedJob.id) && "\u26cf".equals(oldIcon)) {
                            loadedJob.icon = "egk:textures/item/icons/mine_cart.png";
                            changed = true;
                        } else if ("pescar".equals(loadedJob.id)) {
                            if ("\ud83d\udc1f".equals(oldIcon)) {
                                loadedJob.icon = "egk:textures/item/icons/fish.png";
                                changed = true;
                            }
                            if (!loadedJob.isActive) {
                                loadedJob.isActive = true;
                                changed = true;
                            }
                        } else if ("gunoier".equals(loadedJob.id) && "\ud83d\uddd1".equals(oldIcon)) {
                            loadedJob.icon = "egk:textures/item/icons/garbage_truck.png";
                            changed = true;
                        } else if ("hoteon".equals(loadedJob.id)) {
                            if ("\u26a1".equals(oldIcon)) {
                                loadedJob.icon = "egk:textures/item/icons/signal_tower.png";
                                changed = true;
                            }
                            if (!loadedJob.isActive) {
                                loadedJob.isActive = true;
                                changed = true;
                            }
                        } else if ("spart_masini".equals(loadedJob.id) && "\ud83d\ude97".equals(oldIcon)) {
                            loadedJob.icon = "egk:textures/item/icons/car_theft.png";
                            changed = true;
                        } else if ("facut_cocaina".equals(loadedJob.id) && "\u2744".equals(oldIcon)) {
                            loadedJob.icon = "egk:textures/item/icons/cannabis.png";
                            changed = true;
                        } else if ("spart_cavouri".equals(loadedJob.id) && "\u26b0".equals(oldIcon)) {
                            loadedJob.icon = "egk:textures/item/icons/coffin.png";
                            changed = true;
                        } else if ("padurar".equals(loadedJob.id) && "\ud83e\ude93".equals(oldIcon)) {
                            loadedJob.icon = "egk:textures/item/icons/lumberjack.png";
                            loadedJob.title = "Padurar / Taietor";
                            loadedJob.isActive = true;
                            changed = true;
                        } else if ("gunoier".equals(loadedJob.id) && loadedJob.title.contains("Inactiv")) {
                            loadedJob.title = "Gunoier (Salubritate)";
                            changed = true;
                        } else if ("constructor".equals(loadedJob.id)) {
                            if (oldIcon == null || oldIcon.contains("builder_hammer") || !oldIcon.equals(defJob.icon)) {
                                loadedJob.icon = "egk:textures/item/icons/constructor.png";
                                changed = true;
                            }
                        } else if ("vanator".equals(loadedJob.id)) {
                            if (oldIcon == null || !oldIcon.equals(defJob.icon)) {
                                loadedJob.icon = defJob.icon;
                                changed = true;
                            }
                        }
                        if (loadedJob.title != null && (loadedJob.title.contains("Inactiv") || loadedJob.title.contains("inactiv")) && !(cleanTitle = loadedJob.title.replace(" (Inactiv)", "").replace(" (inactiv)", "").replace("(Inactiv)", "").replace("(inactiv)", "").replace(" Inactiv", "").replace(" inactiv", "")).equals(loadedJob.title)) {
                            loadedJob.title = cleanTitle;
                            changed = true;
                        }
                        if (!changed) break;
                        JobDatabase.saveJobConfig(loadedJob);
                        migrated = true;
                        break;
                    }
                    if (found) continue;
                    EJobs.LOGGER.info("Seeding missing default job config to database: " + defJob.id);
                    JobDatabase.saveJobConfig(defJob);
                    CACHED_JOBS.add(defJob);
                    seededAny = true;
                }
                if (migrated || seededAny) {
                    EJobs.LOGGER.info("Successfully updated and seeded job configurations in database.");
                }
                // FlowCity etapa 2: joburile aduse acum erau salvate ca inactive in etapa 1; le activam o singura data
                // (fisierul-marcaj opreste reactivarea daca un admin le dezactiveaza dupa aceea)
                java.nio.file.Path marker = java.nio.file.Paths.get("config", "flowcity-joburi-etapa2.activat");
                if (!java.nio.file.Files.exists(marker)) {
                    for (Job j : CACHED_JOBS) {
                        if (java.util.Arrays.asList("fermier", "courier", "tirist", "pizzachef", "electrician", "gunoier").contains(j.id) && !j.isActive) {
                            j.isActive = true;
                            JobDatabase.saveJobConfig(j);
                            EJobs.LOGGER.info("[Joburi] Activat jobul adus in etapa 2: " + j.id);
                        }
                    }
                    try {
                        java.nio.file.Files.createDirectories(marker.getParent());
                        java.nio.file.Files.writeString(marker, "joburile din etapa 2 au fost activate\n");
                    } catch (java.io.IOException e) {
                        EJobs.LOGGER.warn("[Joburi] Nu am putut scrie " + marker, e);
                    }
                }
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load jobs configuration", ex);
            return null;
        })).join();
    }

    public static List<Job> getJobs() {
        return CACHED_JOBS;
    }

    public static Job getJob(String id) {
        for (Job job : CACHED_JOBS) {
            if (!job.id.equals(id)) continue;
            return job;
        }
        return null;
    }

    public static void updateJob(Job updatedJob) {
        for (int i = 0; i < CACHED_JOBS.size(); ++i) {
            if (!JobConfigManager.CACHED_JOBS.get((int)i).id.equals(updatedJob.id)) continue;
            CACHED_JOBS.set(i, updatedJob);
            break;
        }
        JobDatabase.saveJobConfig(updatedJob);
    }

    private static void populateDefaults() {
        List<Job> defaults = JobConfigManager.getDefaultJobs();
        CACHED_JOBS.addAll(defaults);
        for (Job job : defaults) {
            JobDatabase.saveJobConfig(job);
        }
    }

    private static List<Job> getDefaultJobs() {
        ArrayList<Job> defaults = new ArrayList<Job>();
        defaults.add(new Job("fermier", "Fermier", "legal", 0, "1,500", "Usor", "egk:textures/item/icons/tractor.png", -15681151, -16411031, "Cultiva pamantul, planteaza recolte si vinde-le la siloz.", "Fermierii asigura hrana intregului oras. Poti lucra cu utilaje performante precum tractoare, semanatori si fertilizatoare pentru a-ti maximiza profitul.", List.of("Mergi la ferma centrala", "Cumpara seminte si fertilizator", "Planteaza, fertilizeaza si recolteaza", "Descarca recolta la siloz"), "Ferma Centrala, Zona de Nord", true));
        defaults.add(new Job("courier", "Courier", "legal", 0, "1,300", "Usor", "egk:textures/item/icons/package.png", -12877066, -14326805, "Livreaza pachete catre locuitorii si afacerile din oras.", "Un job simplu si relaxant. Preia duba de curierat, incarca pachetele din depozit si urmeaza GPS-ul pentru a le livra direct la usile clientilor.", List.of("Mergi la depozitul de curierat", "Spawn-eaza duba de livrare", "Incarca pachetele din depozit", "Livreaza la adresele indicate pe GPS"), "Depozitul DPD, Centrul Orasului", true));
        defaults.add(new Job("tirist", "Sofer de Tir (Logist)", "legal", 5, "2,200", "Mediu", "egk:textures/item/icons/truck.png", -10262799, -11581723, "Livreaza marfuri grele si remorci in intreg orasul.", "Condu camioane uriase de transport. Vei prelua remorci frigorifice sau cu materiale si le vei transporta in siguranta la depozitele din Los Santos.", List.of("Mergi la depozitul logistic de tiruri", "Ataseaza remorca la capul tractor", "Urmeaza traseul indicat de GPS", "Descarca marfurile fara sa avariezi remorca"), "Depozitul Logistic, Autostrada de Vest", true));
        defaults.add(new Job("pizzachef", "Pizza Chef & Livrator", "legal", 0, "1,100", "Foarte Usor", "egk:textures/item/icons/pizza_delivery.png", -680437, -2525434, "Prepara pizza proaspata in cuptor si livreaz-o clientilor.", "Devino un bucatar iscusit. Pregateste aluatul, adauga sos, branza si ingrediente proaspete, coace pizza la temperatura optima si livreaza-o rapid cu scooterul.", List.of("Mergi la pizzeria din oras", "Prepara ingredientele in bucatarie", "Coace pizza fara sa o arzi", "Incarca scooterul si livreaza pizza calda"), "Burgershot & Pizzerie, Downtown", true));
        defaults.add(new Job("electrician", "Electrician Auto/Cladiri", "legal", 10, "2,800", "Mediu", "egk:textures/item/icons/cpu.png", -1395960, -3503612, "Repara panouri electrice si retele de inalta tensiune.", "Rezolva problemele electrice din oras. Depaneaza cablurile defecte, balanseaza circuitele in minigame-uri si asigura functionarea retelei din cladiri.", List.of("Mergi la sediul central al electricianilor", "Spawn-eaza utilitara de serviciu", "Deplaseaza-te la panourile defecte", "Rezolva minigame-urile de conexiune"), "Centrala Electrica, Zona Industriala", true));
        defaults.add(new Job("sudor", "Sudor", "legal", 10, "2,900", "Mediu", "egk:textures/item/icons/welding_mask.png", -9735552, -13156015, "Sudeaza gratare de fier, tevi de cupru si grinzi metalice.", "Executa lucrari de sudura pe diverse tipuri de structuri metalice din oras. Ai nevoie de masca, electrozi si cap pistolet pentru a realiza imbinarile metalice.", List.of("Mergi la sediul santierului", "Spawn-eaza duba de serviciu", "Deplaseaza-te la elementele metalice defecte", "Realizeaza sudurile folosind electrozii"), "Santierul Central, Zona de Sud", false));
        defaults.add(new Job("miner", "Miner Subteran", "legal", 5, "1,400", "Mediu", "egk:textures/item/icons/mine_cart.png", -10193781, -12102295, "Extrage minereuri pretioase din adancuri si preda-le.", "O cariera miniera in adancurile din Sandy Shores. Strange minereurile si preda-le la NPC-ul din depozit pentru a fi platit.", List.of("Mergi la zona miniera marcata", "Sparge minereurile pentru a obtine piatra de job", "Du piatra la NPC-ul din depozit", "Colecteaza payout-ul din meniu"), "Mina Sandy Shores", true));
        defaults.add(new Job("padurar", "Padurar / Taietor", "legal", 0, "1,400", "Usor", "egk:textures/item/icons/lumberjack.png", -15681151, -16484265, "Colecteaza lemn din zonele marcate si preda-l la firma.", "Ocupa-te de taierea bustenilor din zonele forestiere amenajate. Strange lemnele si preda-le la NPC-ul din depozitul forestier pentru a fi platit.", List.of("Mergi la zona forestiera marcata", "Taie copaci pentru a obtine busteni de job", "Du bustenii la NPC-ul din depozit", "Colecteaza payout-ul din meniu"), "Depozitul Forestier, Paleto Forest", true));
        defaults.add(new Job("pescar", "Pescar Profesionist", "legal", 0, "1,500", "Usor", "egk:textures/item/icons/fish.png", -15817239, -16612153, "Prinde specii rari de pesti in zone speciale si preda-le.", "Ocupa-te de pescuitul in zonele speciale marcate de admini. Finalizeaza minijocurile interactive pentru a prinde pestii si preda-i la NPC-ul din dispecerat pentru a obtine profit.", List.of("Mergi la dispeceratul de pescuit", "Intra de serviciu ca pescar", "Deplaseaza-te in zonele de pescuit", "Finalizeaza corect minijocurile pe ecran", "Preda pestii prinsi pentru a fi platit"), "Dispeceratul de Pescuit, Pier", true));
        defaults.add(new Job("gunoier", "Gunoier (Salubritate)", "legal", 0, "1,550", "Foarte Usor", "egk:textures/item/icons/garbage_truck.png", -11840157, -13156015, "Curata strazile de deseuri menajere si mentine orasul curat.", "Aduna tomberoanele si sacii de pe strazile orasului intr-o echipa de salubrizare. Aduna sacii, compacteaza-i in camion si descarca-i la rampa.", List.of("Preia camionul de gunoi de la sediu", "Aduna sacii menajeri de pe strazi", "Arunca deseurile in compactatorul masinii", "Descarca la groapa de gunoi pentru payout"), "Centrul de Salubrizare, Sud", true));
        defaults.add(new Job("constructor", "Constructor", "legal", 0, "2,500", "Mediu", "egk:textures/item/icons/constructor.png", -429290, -1419252, "Construieste structuri monolitice, toarna beton si lucreaza pe santier.", "Executa lucrari complete de constructie pe santierele autorizate. Asambleaza cofraje, bate cuie, prepara si toarna beton cu betoniera si roaba, si remodeleaza terenul prin demolare.", List.of("Mergi pe un santier de constructii autorizat", "Intra in tura si echipeaza trusa de scule (/constructor)", "Monteaza si bate cofrajele din lemn", "Prepara beton la betoniera si toarna cu roaba", "Demoleaza structuri vechi cu picamerul si incaseaza salariul"), "Santierele de Constructii Autorizate", false));
        defaults.add(new Job("vanator", "Vanator (Wildlife)", "legal", 5, "2,400", "Mediu", "egk:textures/item/icons/hunting_rifle.png", -15368131, -15309516, "Vaneaza animale salbatice in zone autorizate si transeaza carcasele.", "Echipeaza-te cu arma TACZ autorizata, mergi in zonele de vanatoare, doboara tintele si foloseste cutitul de vanatoare in minijocul de transare pentru a recolta carne, blana si trofee valoroase.", List.of("Mergi la cabana de vanatoare sau foloseste /vanator", "Intra in tura pentru a primi arma si cutitul", "Deplaseaza-te in padure sau foloseste GPS din meniul /vanator", "Doboara animalele si foloseste cutitul pe carcase", "Incaseaza salariul si bonusurile de nivel"), "Cabana Forestiera, Paleto Bay", false));
        defaults.add(new Job("hoteon", "Hot Componente E.ON", "illegal", 15, "0", "Dificil", "egk:textures/item/icons/signal_tower.png", -8635667, -9623335, "Fura cabluri si componente din instalatiile electrice E.ON.", "O activitate ilegala de furt si vandalism electric. Foloseste clestele pentru a deschide panourile sau motoarele electrice si extrage bobine, baterii, procesoare si cabluri de cupru.", List.of("Procura un cleste de lucru", "Localizeaza motoarele sau panourile electrice E.ON", "Foloseste clestele pentru a initia demontarea", "Finalizeaza minijocul fara sa te electrocutezi"), "Zone Electrice / Transformatoare E.ON", true));
        defaults.add(new Job("spart_masini", "Spart Masini", "illegal", 10, "0", "Mediu", "egk:textures/item/icons/car_theft.png", -1096636, -4645860, "Sparge si fura vehicule din Los Santos. (In curand)", "Deconecteaza alarmele si porneste masinile prin scurtcircuit pentru a le duce la dezmembrari.", List.of("Procura o surubelnita sau decodor", "Identifica masina tinta", "Sparge incuietoarea si porneste motorul", "Livreaza vehiculul la garajul ilegal"), "Strazi Los Santos", false));
        defaults.add(new Job("facut_cocaina", "Laborator Cocaina", "illegal", 30, "0", "Extrem", "egk:textures/item/icons/cannabis.png", -1292135, -4319139, "Produce substante ilegale in laboratoare clandestine.", "Gestioneaza un laborator secret de substante. Evita scanarile LSPD si vinde marfa cartelurilor.", List.of("Cumpara chimicale de contrabanda", "Amesteca substantele la laborator", "Impacheteaza marfa finita", "Livreaza clientilor ascunsi"), "Locatie Ascunsa (IC)", false));
        defaults.add(new Job("spart_cavouri", "Spart Cavouri", "illegal", 20, "0", "Mediu", "egk:textures/item/icons/coffin.png", -16337196, -16215630, "Jaf de morminte si cavouri in cimitir.", "Devalizeaza cavourile vechi din cimitir la adapostul noptii pentru bijuterii valoroase.", List.of("Procura o ranga si lanterna", "Mergi la cimitir dupa miezul noptii", "Sparge usile cavourilor vechi", "Fura relicvele si vinde-le la pawn shop"), "Cimitirul din Los Santos", true));
        return defaults;
    }
}
