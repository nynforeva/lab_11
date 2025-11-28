package com.unified.system;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class UnifiedSystem {

    public static abstract class BaseEntityCore {
        protected UUID coreUuid = UUID.randomUUID();
        public UUID id() { return coreUuid; }
    }
    public static class LBook extends BaseEntityCore {
        private String lbTitle;
        private String lbAuthor;
        private String lbISBN;
        private boolean lbAvailable = true;
        public LBook(String t, String a, String i) { lbTitle = t; lbAuthor = a; lbISBN = i; }
        public String title() { return lbTitle; }
        public String author() { return lbAuthor; }
        public String isbn() { return lbISBN; }
        public boolean isAvailable() { return lbAvailable; }
        public void markAsLoaned() { lbAvailable = false; }
        public void markAsAvailable() { lbAvailable = true; }
    }

    public static class LReader extends BaseEntityCore {
        private String lrName;
        private String lrEmail;
        private List<LLoan> lrLoans = new ArrayList<>();
        public LReader(String n, String e) { lrName = n; lrEmail = e; }
        public UUID readerId() { return coreUuid; }
        public String name() { return lrName; }
        public String email() { return lrEmail; }
        public List<LLoan> loans() { return Collections.unmodifiableList(lrLoans); }
        public void borrowBook(LLoan loan) { lrLoans.add(loan); }
        public void returnBook(LLoan loan) { lrLoans.remove(loan); }
    }

    public static class LLibrarian extends BaseEntityCore {
        private String llName;
        private String llPosition;
        private Set<String> llActionLog = new LinkedHashSet<>();
        public LLibrarian(String n, String p) { llName = n; llPosition = p; }
        public UUID librarianId() { return coreUuid; }
        public void addBook(LBook book, LibraryRepository repo) { repo.addBook(book); log("ADD_BOOK:"+book.isbn()); }
        public void removeBook(LBook book, LibraryRepository repo) { repo.removeBook(book); log("REMOVE_BOOK:"+book.isbn()); }
        public void registerReader(LReader r, LibraryRepository repo) { repo.addReader(r); log("REGISTER_READER:"+r.readerId()); }
        public void removeReader(LReader r, LibraryRepository repo) { repo.removeReader(r); log("REMOVE_READER:"+r.readerId()); }
        private void log(String action) { llActionLog.add(LocalDateTime.now()+"|"+action); }
        public Set<String> actionLog() { return Collections.unmodifiableSet(llActionLog); }
    }

    public static class LLoan extends BaseEntityCore {
        private LBook loanBook;
        private LReader loanReader;
        private LocalDate loanDate;
        private LocalDate returnDate;
        private boolean loanCompleted = false;
        public LLoan(LBook b, LReader r, LocalDate ld) { loanBook = b; loanReader = r; loanDate = ld; }
        public void issueLoan() { loanBook.markAsLoaned(); loanReader.borrowBook(this); }
        public void completeLoan(LocalDate rd) { loanBook.markAsAvailable(); returnDate = rd; loanReader.returnBook(this); loanCompleted = true; }
        public LBook book() { return loanBook; }
        public LReader reader() { return loanReader; }
        public LocalDate loanDate() { return loanDate; }
        public LocalDate returnDate() { return returnDate; }
        public boolean isCompleted() { return loanCompleted; }
    }

    public static class LibraryRepository {
        private Map<UUID,LBook> bookMap = new ConcurrentHashMap<>();
        private Map<UUID,LReader> readerMap = new ConcurrentHashMap<>();
        private Map<UUID,LLoan> loanMap = new ConcurrentHashMap<>();
        public void addBook(LBook b) { bookMap.put(b.id(), b); }
        public void removeBook(LBook b) { bookMap.remove(b.id()); }
        public void addReader(LReader r) { readerMap.put(r.id(), r); }
        public void removeReader(LReader r) { readerMap.remove(r.id()); }
        public Optional<LBook> findBookByISBN(String isbn) { return bookMap.values().stream().filter(b->b.isbn().equals(isbn)).findFirst(); }
        public List<LBook> searchByTitle(String titlePart) { List<LBook> out = new ArrayList<>(); for(LBook b: bookMap.values()) if(b.title().toLowerCase().contains(titlePart.toLowerCase())) out.add(b); return out; }
        public List<LBook> borrowedBooks() { List<LBook> out=new ArrayList<>(); for(LBook b: bookMap.values()) if(!b.isAvailable()) out.add(b); return out; }
        public List<LBook> availableBooks() { List<LBook> out=new ArrayList<>(); for(LBook b: bookMap.values()) if(b.isAvailable()) out.add(b); return out; }
        public void registerLoan(LLoan loan) { loanMap.put(loan.id(), loan); }
        public void completeLoan(LLoan loan, LocalDate returnDate) { loan.completeLoan(returnDate); }
    }

    public static class LFactory {
        public static LBook createBook(String t, String a, String i) { return new LBook(t,a,i); }
        public static LReader createReader(String n, String e) { return new LReader(n,e); }
        public static LLibrarian createLibrarian(String n, String p) { return new LLibrarian(n,p); }
    }

    public interface IUserInterface {
        UUID personId();
        String fullName();
    }

    public static abstract class MPerson extends BaseEntityCore implements IUserInterface {
        protected String mpName;
        protected LocalDate mpBirth;
        protected String mpAddress;
        public MPerson(String n, LocalDate b, String a) { mpName = n; mpBirth = b; mpAddress = a; }
        public UUID personId() { return coreUuid; }
        public String fullName() { return mpName; }
        public LocalDate birthDate() { return mpBirth; }
        public String address() { return mpAddress; }
        public void updateAddress(String a) { mpAddress = a; }
    }

    public static class MPatient extends MPerson {
        private List<MMedicalRecordEntry> mpRecords = new ArrayList<>();
        public MPatient(String n, LocalDate b, String a) { super(n,b,a); }
        public void addRecord(MMedicalRecordEntry e) { mpRecords.add(e); }
        public List<MMedicalRecordEntry> records() { return Collections.unmodifiableList(mpRecords); }
        public void bookAppointment(MAppointment appt, MedicalRepository repo) { repo.addAppointment(appt); }
    }

    public static abstract class MStaff extends MPerson {
        protected String msSpecialization;
        protected Map<LocalDate, List<String>> msSchedule = new HashMap<>();
        public MStaff(String n, LocalDate b, String a, String s) { super(n,b,a); msSpecialization = s; }
        public void updateSchedule(LocalDate d, List<String> slots) { msSchedule.put(d, slots); }
        public Map<LocalDate, List<String>> schedule() { return Collections.unmodifiableMap(msSchedule); }
    }

    public static class MDoctor extends MStaff {
        private String mdRoom;
        public MDoctor(String n, LocalDate b, String a, String s, String r) { super(n,b,a,s); mdRoom = r; }
        public void assignTreatment(MPrescription p, MedicalRepository repo) { repo.addPrescription(p); }
        public void updateDoctorSchedule(LocalDate d, List<String> slots) { updateSchedule(d, slots); }
    }

    public static class MAppointment extends BaseEntityCore {
        private LocalDate apptDate;
        private String apptTime;
        private MPatient apptPatient;
        private MDoctor apptDoctor;
        private String apptStatus;
        public MAppointment(LocalDate d, String t, MPatient p, MDoctor m) { apptDate = d; apptTime = t; apptPatient = p; apptDoctor = m; apptStatus = "SCHEDULED"; }
        public void create() { apptStatus = "SCHEDULED"; }
        public void cancel() { apptStatus = "CANCELLED"; }
        public void complete() { apptStatus = "COMPLETED"; }
        public String status() { return apptStatus; }
    }

    public static class MMedicalRecordEntry extends BaseEntityCore {
        private LocalDate entryDate;
        private String entryText;
        public MMedicalRecordEntry(LocalDate d, String t) { entryDate = d; entryText = t; }
        public LocalDate date() { return entryDate; }
        public String text() { return entryText; }
    }

    public static class MPrescription extends BaseEntityCore {
        private MDoctor presDoctor;
        private MPatient presPatient;
        private MMedicine presMedicine;
        private String presDosage;
        private LocalDate presValidUntil;
        private boolean presAnnulled = false;
        public MPrescription(MDoctor d, MPatient p, MMedicine m, String dosage, LocalDate until) { presDoctor = d; presPatient = p; presMedicine = m; presDosage = dosage; presValidUntil = until; }
        public void create() {}
        public void update(String dosage, LocalDate until) { presDosage = dosage; presValidUntil = until; }
        public void annul() { presAnnulled = true; }
        public boolean isActive() { return !presAnnulled && LocalDate.now().isBefore(presValidUntil.plusDays(1)); }
    }

    public static class MMedicine extends BaseEntityCore {
        private String mmName;
        private int mmQuantity;
        private LocalDate mmExpiry;
        public MMedicine(String name, int qty, LocalDate exp) { mmName = name; mmQuantity = qty; mmExpiry = exp; }
        public String name() { return mmName; }
        public int quantity() { return mmQuantity; }
        public LocalDate expiry() { return mmExpiry; }
        public void order(int q) { mmQuantity += q; }
        public boolean issue(int q) { if(q<=mmQuantity) { mmQuantity -= q; return true; } return false; }
        public void writeOff(int q) { mmQuantity = Math.max(0, mmQuantity - q); }
    }

    public static class MedicalRepository {
        private Map<UUID, MPatient> patients = new ConcurrentHashMap<>();
        private Map<UUID, MDoctor> doctors = new ConcurrentHashMap<>();
        private Map<UUID, MAppointment> appointments = new ConcurrentHashMap<>();
        private Map<UUID, MPrescription> prescriptions = new ConcurrentHashMap<>();
        private Map<UUID, MMedicine> medicines = new ConcurrentHashMap<>();
        public void addPatient(MPatient p) { patients.put(p.id(), p); }
        public void addDoctor(MDoctor d) { doctors.put(d.id(), d); }
        public void addAppointment(MAppointment a) { appointments.put(a.id(), a); }
        public void addPrescription(MPrescription p) { prescriptions.put(p.id(), p); }
        public void addMedicine(MMedicine m) { medicines.put(m.id(), m); }
        public List<MAppointment> findAppointmentsByPatient(UUID pid) { List<MAppointment> out = new ArrayList<>(); for(MAppointment a: appointments.values()) if(a.apptPatient()!=null && a.apptPatient().id().equals(pid)) out.add(a); return out; }
        public Optional<MMedicine> findMedicineByName(String name) { return medicines.values().stream().filter(m->m.name().equalsIgnoreCase(name)).findFirst(); }
    }

    private static class MedicalRepositoryAccessor {
        static MPatient getPatient(MAppointment a) { return a.apptPatient; }
    }

    public interface IUserServiceI {
        UUID register(String username, String contact);
        Optional<UserDTO> findUser(UUID id);
    }

    public static class UserDTO {
        public UUID userId;
        public String username;
        public String contact;
        public UserDTO(UUID u, String n, String c) { userId = u; username = n; contact = c; }
    }

    public interface IProductService {
        UUID addProduct(ProductDTO p);
        Optional<ProductDTO> getProduct(UUID id);
        List<ProductDTO> searchByName(String name);
    }

    public static class ProductDTO {
        public UUID productId;
        public String name;
        public String description;
        public double price;
        public int stock;
        public ProductDTO(String n, String d, double p, int s) { productId = UUID.randomUUID(); name = n; description = d; price = p; stock = s; }
    }

    public interface IOrderService {
        UUID createOrder(UUID userId, List<OrderLine> lines);
        Optional<OrderDTO> getOrder(UUID orderId);
        void cancelOrder(UUID orderId);
    }

    public static class OrderLine {
        public UUID productId;
        public int quantity;
        public OrderLine(UUID p, int q) { productId = p; quantity = q; }
    }

    public static class OrderDTO {
        public UUID orderId;
        public UUID userId;
        public List<OrderLine> lines;
        public String status;
        public double total;
        public OrderDTO(UUID o, UUID u, List<OrderLine> l, String s, double t) { orderId = o; userId = u; lines = l; status = s; total = t; }
    }

    public interface IPaymentService {
        UUID processPayment(UUID orderId, double amount, String method);
        String paymentStatus(UUID paymentId);
    }

    public interface INotificationService {
        void notifyUser(UUID userId, String message);
    }

    public static class InMemoryUserService implements IUserServiceI {
        private Map<UUID, UserDTO> users = new ConcurrentHashMap<>();
        public UUID register(String username, String contact) { UserDTO u = new UserDTO(UUID.randomUUID(), username, contact); users.put(u.userId,u); return u.userId; }
        public Optional<UserDTO> findUser(UUID id) { return Optional.ofNullable(users.get(id)); }
    }

    public static class InMemoryProductService implements IProductService {
        private Map<UUID, ProductDTO> products = new ConcurrentHashMap<>();
        public UUID addProduct(ProductDTO p) { products.put(p.productId, p); return p.productId; }
        public Optional<ProductDTO> getProduct(UUID id) { return Optional.ofNullable(products.get(id)); }
        public List<ProductDTO> searchByName(String name) { List<ProductDTO> out = new ArrayList<>(); for(ProductDTO p: products.values()) if(p.name.toLowerCase().contains(name.toLowerCase())) out.add(p); return out; }
    }

    public static class InMemoryOrderService implements IOrderService {
        private Map<UUID, OrderDTO> orders = new ConcurrentHashMap<>();
        private IProductService prodSvc;
        private IPaymentService paySvc;
        private INotificationService noteSvc;
        public InMemoryOrderService(IProductService p, IPaymentService pay, INotificationService n) { prodSvc = p; paySvc = pay; noteSvc = n; }
        public UUID createOrder(UUID userId, List<OrderLine> lines) {
            double total = 0;
            for(OrderLine ol: lines) {
                Optional<ProductDTO> pd = prodSvc.getProduct(ol.productId);
                if(pd.isPresent()) total += pd.get().price * ol.quantity;
            }
            UUID oid = UUID.randomUUID();
            OrderDTO dto = new OrderDTO(oid,userId,lines,"CREATED",total);
            orders.put(oid,dto);
            noteSvc.notifyUser(userId,"Order created: "+oid);
            return oid;
        }
        public Optional<OrderDTO> getOrder(UUID orderId) { return Optional.ofNullable(orders.get(orderId)); }
        public void cancelOrder(UUID orderId) { OrderDTO o = orders.get(orderId); if(o!=null) { o.status = "CANCELLED"; noteSvc.notifyUser(o.userId,"Order cancelled: "+orderId); } }
    }

    public static class SimplePaymentService implements IPaymentService {
        private Map<UUID, String> payments = new ConcurrentHashMap<>();
        public UUID processPayment(UUID orderId, double amount, String method) { UUID pid = UUID.randomUUID(); payments.put(pid, "COMPLETED"); return pid; }
        public String paymentStatus(UUID paymentId) { return payments.getOrDefault(paymentId, "UNKNOWN"); }
    }

    public static class SimpleNotificationService implements INotificationService {
        public void notifyUser(UUID userId, String message) {}
    }

    public interface IUserManagementAPI {
        UUID createUser(String name, String role);
        Optional<UserDTO> getUser(UUID id);
    }

    public interface IRoutePlannerAPI {
        RoutePlan calculateRoute(Location from, Location to, List<Location> waypoints);
    }

    public static class Location {
        public double lat;
        public double lon;
        public Location(double la, double lo) { lat = la; lon = lo; }
    }

    public static class RoutePlan {
        public List<Location> route;
        public double distanceKm;
        public double estimatedMinutes;
        public RoutePlan(List<Location> r, double d, double m) { route = r; distanceKm = d; estimatedMinutes = m; }
    }

    public interface IOrderManagementAPI {
        UUID createLogisticOrder(UUID clientId, Location pickup, Location dropoff);
        void assignToDriver(UUID orderId, UUID driverId);
    }

    public interface ITransportMonitorAPI {
        void updatePosition(UUID vehicleId, Location loc);
        Optional<Location> getLastKnown(UUID vehicleId);
    }

    public static class TransportUserService implements IUserManagementAPI {
        private Map<UUID, UserDTO> users = new ConcurrentHashMap<>();
        public UUID createUser(String name, String role) { UserDTO u = new UserDTO(UUID.randomUUID(), name, role); users.put(u.userId,u); return u.userId; }
        public Optional<UserDTO> getUser(UUID id) { return Optional.ofNullable(users.get(id)); }
    }

    public static class SimpleRoutePlanner implements IRoutePlannerAPI {
        public RoutePlan calculateRoute(Location from, Location to, List<Location> waypoints) {
            List<Location> path = new ArrayList<>();
            path.add(from);
            if(waypoints!=null) path.addAll(waypoints);
            path.add(to);
            return new RoutePlan(path, 12.5, 25.0);
        }
    }

    public static class TransportOrderManagement implements IOrderManagementAPI {
        private Map<UUID, LogisticOrder> logisticOrders = new ConcurrentHashMap<>();
        public UUID createLogisticOrder(UUID clientId, Location pickup, Location dropoff) {
            LogisticOrder o = new LogisticOrder(clientId, pickup, dropoff);
            logisticOrders.put(o.orderId(), o);
            return o.orderId();
        }
        public void assignToDriver(UUID orderId, UUID driverId) { LogisticOrder o = logisticOrders.get(orderId); if(o!=null) o.assignDriver(driverId); }
    }

    public static class LogisticOrder {
        private UUID oid = UUID.randomUUID();
        private UUID clientId;
        private Location pickup;
        private Location dropoff;
        private UUID driverId;
        private String status = "NEW";
        public LogisticOrder(UUID c, Location p, Location d) { clientId = c; pickup = p; dropoff = d; }
        public UUID orderId() { return oid; }
        public void assignDriver(UUID did) { driverId = did; status = "ASSIGNED"; }
        public void updateStatus(String s) { status = s; }
    }

    public static class TransportMonitor implements ITransportMonitorAPI {
        private Map<UUID, Location> lastLocations = new ConcurrentHashMap<>();
        public void updatePosition(UUID vehicleId, Location loc) { lastLocations.put(vehicleId, loc); }
        public Optional<Location> getLastKnown(UUID vehicleId) { return Optional.ofNullable(lastLocations.get(vehicleId)); }
    }

    public static class MedicineInventory {
        private static volatile MedicineInventory instance;
        private Map<UUID, MMedicine> stock = new ConcurrentHashMap<>();
        private MedicineInventory(){}
        public static MedicineInventory getInstance() {
            if(instance==null) {
                synchronized (MedicineInventory.class) {
                    if(instance==null) instance = new MedicineInventory();
                }
            }
            return instance;
        }
        public void addStock(MMedicine m) { stock.put(m.id(), m); }
        public Optional<MMedicine> findByName(String name) { return stock.values().stream().filter(x->x.name().equalsIgnoreCase(name)).findFirst(); }
    }

    public static class ProductFactory {
        public static ProductDTO createPhysical(String name, String desc, double price, int stock) { return new ProductDTO(name,desc,price,stock); }
    }

    public static class MedicineFactory {
        public static MMedicine createMedicine(String name, int qty, LocalDate expiry) { return new MMedicine(name, qty, expiry); }
    }

    public static void main(String[] args) {
        LibraryRepository libRepo = new LibraryRepository();
        LLibrarian libAdmin = LFactory.createLibrarian("DAvid","Senior");
        LBook b1 = LFactory.createBook("Шаблоны сред","Кара","978-1");
        LBook b2 = LFactory.createBook("Алгоритмы содействия при аномальной жаре","Ликер","978-2");
        libAdmin.addBook(b1, libRepo);
        libAdmin.addBook(b2, libRepo);
        LReader reader = LFactory.createReader("Адина","adinaloh@mail");
        libAdmin.registerReader(reader, libRepo);
        LLoan loan = new LLoan(b1, reader, LocalDate.now());
        loan.issueLoan();
        libRepo.registerLoan(loan);

        MedicalRepository medRepo = new MedicalRepository();
        MDoctor doc = new MDoctor("Dr.Smith", LocalDate.of(1980,1,1), "Clinic St", "Therapy", "101");
        MPatient pat = new MPatient("John Doe", LocalDate.of(1990,5,5), "Home St");
        medRepo.addDoctor(doc);
        medRepo.addPatient(pat);
        MAppointment appt = new MAppointment(LocalDate.now().plusDays(3),"10:00",pat,doc);
        medRepo.addAppointment(appt);
        MMedicine med = MedicineFactory.createMedicine("Paracetamol",100, LocalDate.now().plusMonths(12));
        medRepo.addMedicine(med);
        MedicineInventory.getInstance().addStock(med);

        IUserServiceI userSvc = new InMemoryUserService();
        IProductService prodSvc = new InMemoryProductService();
        IPaymentService paySvc = new SimplePaymentService();
        INotificationService noteSvc = new SimpleNotificationService();
        IOrderService orderSvc = new InMemoryOrderService(prodSvc,paySvc,noteSvc);

        UUID userId = userSvc.register("client1","contact");
        ProductDTO prod = ProductFactory.createPhysical("Widget","Nice widget",19.99,100);
        UUID pid = prodSvc.addProduct(prod);
        List<OrderLine> lines = Arrays.asList(new OrderLine(pid,2));
        UUID orderId = orderSvc.createOrder(userId, lines);

        TransportUserService tus = new TransportUserService();
        IRoutePlannerAPI rp = new SimpleRoutePlanner();
        TransportOrderManagement tom = new TransportOrderManagement();
        TransportMonitor monitor = new TransportMonitor();
        UUID client = tus.createUser("Client A","client");
        UUID logisticOrder = tom.createLogisticOrder(client, new Location(43.25,76.9), new Location(43.3,76.95));
        RoutePlan plan = rp.calculateRoute(new Location(43.25,76.9), new Location(43.3,76.95), null);
        monitor.updatePosition(UUID.randomUUID(), new Location(43.26,76.91));
    }
}
