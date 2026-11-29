package ro.solarstudios.flowcity.bridge.stores;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Evidenta financiara si de personal a unui magazin: proprietar, angajati (rol + salariu), casa (incasari), facturi si salarizare.
 * Casa nu coboara niciodata sub 0; salariile se platesc doar daca exista bani in casa (altfel raman restante, fara datorie negativa).
 */
public final class StoreBooks {
    public enum Role { OWNER, MANAGER, EMPLOYEE }

    public static final class Staff {
        public final UUID id;
        public String name;
        public Role role;
        public double salary;
        public double owed;

        Staff(UUID id, String name, Role role, double salary) {
            this.id = id;
            this.name = name;
            this.role = role;
            this.salary = salary;
        }
    }

    public static final class Invoice {
        public final String no;
        public final long at;
        public final String buyer;
        public final double total;
        public final String summary;

        Invoice(String no, long at, String buyer, double total, String summary) {
            this.no = no;
            this.at = at;
            this.buyer = buyer;
            this.total = total;
            this.summary = summary;
        }
    }

    public static final class Tx {
        public final long at;
        public final String kind; // SALE | WITHDRAW | DEPOSIT | RESTOCK | SALARY
        public final double amount; // + intra in casa, - iese
        public final String note;

        Tx(long at, String kind, double amount, String note) {
            this.at = at;
            this.kind = kind;
            this.amount = amount;
            this.note = note;
        }
    }

    private final String store;
    private UUID owner;
    private String ownerName = "";
    private double till;
    private double totalSales;
    private int invoiceSeq;
    private final Map<UUID, Staff> staff = new LinkedHashMap<>();
    private final List<Invoice> invoices = new ArrayList<>();
    private final List<Tx> txs = new ArrayList<>();

    public StoreBooks(String store) {
        this.store = store;
    }

    private static double r2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private void tx(long now, String kind, double amount, String note) {
        txs.add(new Tx(now, kind, amount, note));
        if (txs.size() > 1500) txs.subList(0, txs.size() - 1500).clear();
    }

    public synchronized UUID owner() {
        return owner;
    }

    public synchronized String ownerName() {
        return ownerName;
    }

    public synchronized double till() {
        return till;
    }

    public synchronized double totalSales() {
        return totalSales;
    }

    public synchronized boolean hasOwner() {
        return owner != null;
    }

    public synchronized void setOwner(UUID id, String name) {
        owner = id;
        ownerName = name == null ? "" : name;
        if (id == null) return;
        Staff s = staff.get(id);
        if (s == null) staff.put(id, new Staff(id, name, Role.OWNER, 0));
        else {
            s.role = Role.OWNER;
            s.name = name;
        }
        for (Staff o : staff.values()) if (!o.id.equals(id) && o.role == Role.OWNER) o.role = Role.MANAGER;
    }

    public synchronized Role roleOf(UUID id) {
        Staff s = staff.get(id);
        return s == null ? null : s.role;
    }

    public synchronized boolean canManage(UUID id) {
        Role r = roleOf(id);
        return r == Role.OWNER || r == Role.MANAGER;
    }

    public synchronized List<Staff> staff() {
        return new ArrayList<>(staff.values());
    }

    public synchronized boolean hire(UUID id, String name, Role role, double salary) {
        if (role == Role.OWNER || salary < 0 || salary > 1_000_000 || id == null) return false;
        Staff s = staff.get(id);
        if (s != null && s.role == Role.OWNER) return false;
        if (s == null) staff.put(id, new Staff(id, name, role, r2(salary)));
        else {
            s.role = role;
            s.salary = r2(salary);
            s.name = name;
        }
        return true;
    }

    public synchronized boolean fire(UUID id) {
        Staff s = staff.get(id);
        if (s == null || s.role == Role.OWNER) return false;
        staff.remove(id);
        return true;
    }

    /** Vanzare: bani in casa + factura numerotata. */
    public synchronized Invoice sale(long now, String buyer, double total, String summary) {
        total = r2(total);
        if (total <= 0) return null;
        till = r2(till + total);
        totalSales = r2(totalSales + total);
        Invoice inv = new Invoice(store.toUpperCase() + "-" + String.format("%05d", ++invoiceSeq), now, buyer, total, summary);
        invoices.add(inv);
        if (invoices.size() > 800) invoices.subList(0, invoices.size() - 800).clear();
        tx(now, "SALE", total, inv.no + " " + buyer);
        return inv;
    }

    /** Scoate bani din casa (proprietar). Nu poate depasi soldul casei. */
    public synchronized boolean withdraw(long now, double amount, String by) {
        amount = r2(amount);
        if (amount <= 0 || amount > till + 1e-9) return false;
        till = r2(till - amount);
        tx(now, "WITHDRAW", -amount, by);
        return true;
    }

    public synchronized boolean deposit(long now, double amount, String by) {
        amount = r2(amount);
        if (amount <= 0) return false;
        till = r2(till + amount);
        tx(now, "DEPOSIT", amount, by);
        return true;
    }

    /** Plateste din casa o reaprovizionare. */
    public synchronized boolean spend(long now, double amount, String kind, String note) {
        amount = r2(amount);
        if (amount < 0 || amount > till + 1e-9) return false;
        if (amount == 0) return true;
        till = r2(till - amount);
        tx(now, kind, -amount, note);
        return true;
    }

    /**
     * Salarizare: fiecare angajat primeste salariul (plus restantele) cat permite casa, in ordinea angajarii.
     * Intoarce platile efectuate (id -&gt; suma) ca sa fie virate de modul in economia existenta.
     */
    public synchronized Map<UUID, Double> payroll(long now) {
        Map<UUID, Double> paid = new LinkedHashMap<>();
        for (Staff s : staff.values()) {
            if (s.role == Role.OWNER || s.salary <= 0) continue;
            s.owed = r2(s.owed + s.salary);
        }
        for (Staff s : staff.values()) {
            if (s.owed <= 0) continue;
            double pay = Math.min(s.owed, till);
            pay = Math.floor(pay * 100.0) / 100.0;
            if (pay <= 0) continue;
            till = r2(till - pay);
            s.owed = r2(s.owed - pay);
            tx(now, "SALARY", -pay, s.name);
            paid.put(s.id, pay);
        }
        return paid;
    }

    public synchronized List<Invoice> invoices() {
        return new ArrayList<>(invoices);
    }

    public synchronized List<Tx> txs() {
        return new ArrayList<>(txs);
    }

    public synchronized void restore(UUID owner, String ownerName, double till, double totalSales, int seq, List<Staff> st, List<Invoice> inv, List<Tx> tx) {
        this.owner = owner;
        this.ownerName = ownerName == null ? "" : ownerName;
        this.till = till;
        this.totalSales = totalSales;
        this.invoiceSeq = seq;
        staff.clear();
        for (Staff s : st) staff.put(s.id, s);
        invoices.clear();
        invoices.addAll(inv);
        txs.clear();
        txs.addAll(tx);
    }

    public synchronized int seq() {
        return invoiceSeq;
    }

    public static Staff newStaff(UUID id, String name, Role r, double salary, double owed) {
        Staff s = new Staff(id, name, r, salary);
        s.owed = owed;
        return s;
    }

    public static Invoice newInvoice(String no, long at, String buyer, double total, String summary) {
        return new Invoice(no, at, buyer, total, summary);
    }

    public static Tx newTx(long at, String kind, double amount, String note) {
        return new Tx(at, kind, amount, note);
    }
}
