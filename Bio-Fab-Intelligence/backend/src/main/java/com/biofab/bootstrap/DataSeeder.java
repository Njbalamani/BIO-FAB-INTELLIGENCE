package com.biofab.bootstrap;

import com.biofab.domain.entity.*;
import com.biofab.domain.enums.*;
import com.biofab.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Random;

/**
 * Seeds a synthetic but internally-consistent demo dataset so dashboards and
 * analytics have real data stored in PostgreSQL. All values are SIMULATED and
 * clearly labelled as such. No real biological or pharmaceutical conclusions
 * should be drawn from this data.
 */
@Component
@ConditionalOnProperty(name = "biofab.seed.enabled", havingValue = "true", matchIfMissing = false)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final FacilityRepository facilityRepository;
    private final ProductionLineRepository lineRepository;
    private final BioreactorRepository bioreactorRepository;
    private final ProcessSensorRepository sensorRepository;
    private final ProcessReadingRepository readingRepository;
    private final FermentationRunRepository runRepository;
    private final ProductionBatchRepository batchRepository;
    private final RawMaterialRepository materialRepository;
    private final ProcessParameterRepository parameterRepository;
    private final QualityMeasurementRepository qualityRepository;
    private final ProcessDeviationRepository deviationRepository;
    private final EquipmentRepository equipmentRepository;
    private final EquipmentMaintenanceRepository maintenanceRepository;
    private final ProductionMetricRepository metricRepository;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private final Random random = new Random(42);

    public DataSeeder(RoleRepository roleRepository, UserRepository userRepository, FacilityRepository facilityRepository,
                      ProductionLineRepository lineRepository, BioreactorRepository bioreactorRepository,
                      ProcessSensorRepository sensorRepository, ProcessReadingRepository readingRepository,
                      FermentationRunRepository runRepository, ProductionBatchRepository batchRepository,
                      RawMaterialRepository materialRepository, ProcessParameterRepository parameterRepository,
                      QualityMeasurementRepository qualityRepository, ProcessDeviationRepository deviationRepository,
                      EquipmentRepository equipmentRepository, EquipmentMaintenanceRepository maintenanceRepository,
                      ProductionMetricRepository metricRepository,
                      org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.facilityRepository = facilityRepository;
        this.lineRepository = lineRepository;
        this.bioreactorRepository = bioreactorRepository;
        this.sensorRepository = sensorRepository;
        this.readingRepository = readingRepository;
        this.runRepository = runRepository;
        this.batchRepository = batchRepository;
        this.materialRepository = materialRepository;
        this.parameterRepository = parameterRepository;
        this.qualityRepository = qualityRepository;
        this.deviationRepository = deviationRepository;
        this.equipmentRepository = equipmentRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.metricRepository = metricRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Database already seeded ({} users) - skipping seed", userRepository.count());
            return;
        }
        log.info("Seeding BioFab demo dataset (SYNTHETIC/SIMULATED)...");
        seedRolesAndUsers();
        seedFacilities();
        seedMaterials();
        seedEquipment();
        seedMetrics();
        log.info("BioFab demo data seeding complete.");
    }

    private void seedRolesAndUsers() {
        for (RoleName rn : RoleName.values()) {
            roleRepository.findByName(rn).orElseGet(() -> roleRepository.save(new Role(rn)));
        }
        createUser("admin", "admin@biofab.io", "Admin@12345", "System Administrator", "IT", RoleName.ROLE_ADMIN);
        createUser("manager", "manager@biofab.io", "Manager@12345", "Production Manager", "Operations", RoleName.ROLE_MANAGER);
        createUser("operator", "operator@biofab.io", "Operator@12345", "Bioreactor Operator", "Production", RoleName.ROLE_OPERATOR);
        createUser("analyst", "analyst@biofab.io", "Analyst@12345", "Process Analyst", "Data Science", RoleName.ROLE_ANALYST);
        createUser("viewer", "viewer@biofab.io", "Viewer@12345", "QA Viewer", "Quality", RoleName.ROLE_VIEWER);
    }

    private User createUser(String username, String email, String password, String fullName, String dept, RoleName roleName) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(password));
        u.setFullName(fullName);
        u.setDepartment(dept);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        u.addRole(role);
        return userRepository.save(u);
    }

    private void seedFacilities() {
        User operator = userRepository.findByUsername("operator").orElse(null);
        Facility f1 = facility("FAC-EU-01", "Rhein Biologics Plant", "Basel", "Switzerland", FacilityStatus.ACTIVE, 50000.0);
        Facility f2 = facility("FAC-US-01", "Northwind Bioprocessing", "Boston, MA", "USA", FacilityStatus.ACTIVE, 80000.0);
        Facility f3 = facility("FAC-AP-01", "Sakura Fermentation Works", "Osaka", "Japan", FacilityStatus.MAINTENANCE, 30000.0);

        String[][] lines = {
                {"PL-A1", "Monoclonal Antibody Line A", "0"},
                {"PL-A2", "Monoclonal Antibody Line B", "0"},
                {"PL-B1", "Recombinant Protein Line", "1"},
                {"PL-B2", "Vaccine Antigen Line", "1"},
                {"PL-C1", "Probiotic Bulk Line", "2"},
        };
        Facility[] facilityArr = {f1, f2, f3};
        int bioIndex = 1;
        for (String[] l : lines) {
            Facility facility = facilityArr[Integer.parseInt(l[2])];
            ProductionLine pl = new ProductionLine();
            pl.setCode(l[0]);
            pl.setName(l[1]);
            pl.setFacility(facility);
            pl.setStatus(ProductionLineStatus.values()[random.nextInt(ProductionLineStatus.values().length)]);
            pl.setCapacityUnitsPerDay(100 + random.nextInt(400));
            pl.setDescription("Production line for " + l[1]);
            pl = lineRepository.save(pl);

            int bioCount = 2 + random.nextInt(2);
            for (int i = 0; i < bioCount; i++) {
                seedBioreactor(pl, bioIndex++, operator);
            }
        }
    }

    private Facility facility(String code, String name, String loc, String country, FacilityStatus status, double cap) {
        Facility f = new Facility();
        f.setCode(code);
        f.setName(name);
        f.setLocation(loc);
        f.setCountry(country);
        f.setStatus(status);
        f.setProductionCapacityLiters(cap);
        f.setContactEmail(code.toLowerCase() + "@biofab.io");
        f.setDescription("Biomanufacturing facility - " + name);
        return facilityRepository.save(f);
    }

    private void seedBioreactor(ProductionLine pl, int idx, User operator) {
        Bioreactor b = new Bioreactor();
        b.setCode("BR-" + String.format("%03d", idx));
        b.setName("Bioreactor " + idx + " (" + (random.nextBoolean() ? "SUB" : "STR") + ")");
        b.setProductionLine(pl);
        b.setStatus(BioreactorStatus.values()[random.nextInt(BioreactorStatus.values().length)]);
        b.setCapacityLiters(List.of(500.0, 1000.0, 2000.0, 5000.0).get(random.nextInt(4)));
        b.setModel("BioX-" + (1000 + random.nextInt(9000)));
        b.setManufacturer(List.of("Sartorius", "Eppendorf", "Bioengineering").get(random.nextInt(3)));
        b.setInstallDate(Instant.now().minus(random.nextInt(1200), ChronoUnit.DAYS));
        b.setLastCalibrationDate(Instant.now().minus(random.nextInt(120), ChronoUnit.DAYS));
        b.setTotalRunHours(200.0 + random.nextInt(5000));
        b.setSerialNumber("SN-" + (100000 + random.nextInt(899999)));
        b = bioreactorRepository.save(b);

        ParameterType[] types = {ParameterType.TEMPERATURE, ParameterType.PH, ParameterType.DISSOLVED_OXYGEN,
                ParameterType.AGITATION_SPEED, ParameterType.PRESSURE};
        for (ParameterType t : types) {
            ProcessSensor s = new ProcessSensor();
            s.setSensorTag(b.getCode() + "-" + abbreviate(t));
            s.setName(t.name());
            s.setBioreactor(b);
            s.setParameterType(t);
            s.setUnit(unitFor(t));
            s.setStatus(SensorStatus.ACTIVE);
            s.setMqttTopic("biofab/bioreactor/" + b.getId() + "/" + t.name().toLowerCase());
            sensorRepository.save(s);
        }

        if (random.nextBoolean()) {
            seedFermentation(b, operator, types);
        }
    }

    private void seedFermentation(Bioreactor b, User operator, ParameterType[] types) {
        FermentationRun run = new FermentationRun();
        run.setRunCode("RUN-" + b.getCode() + "-" + (1000 + random.nextInt(9000)));
        run.setBioreactor(b);
        FermentationStatus status = random.nextBoolean() ? FermentationStatus.RUNNING : FermentationStatus.HARVESTED;
        run.setStatus(status);
        run.setOrganism(List.of("CHO-K1", "E. coli BL21", "S. cerevisiae", "P. pastoris").get(random.nextInt(4)));
        run.setMedium("Chemically Defined Medium v" + (1 + random.nextInt(3)));
        run.setTargetProduct(List.of("mAb-A", "rhGH", "Insulin Analog", "Antigen-X").get(random.nextInt(4)));
        run.setPlannedDurationHours(72.0 + random.nextInt(120));
        run.setStartTime(Instant.now().minus(random.nextInt(200), ChronoUnit.HOURS));
        run.setInitialVolumeLiters(b.getCapacityLiters() * 0.7);
        run.setOperator(operator);
        run = runRepository.save(run);

        for (ParameterType t : types) {
            ProcessParameter p = new ProcessParameter();
            p.setFermentationRun(run);
            p.setParameterType(t);
            p.setLabel(t.name());
            p.setUnit(unitFor(t));
            double target = targetFor(t);
            p.setTargetValue(target);
            p.setMinValue(target * 0.9);
            p.setMaxValue(target * 1.1);
            parameterRepository.save(p);
        }

        long points = 96;
        for (long i = points; i >= 0; i--) {
            Instant ts = Instant.now().minus(i * 30, ChronoUnit.MINUTES);
            for (ParameterType t : types) {
                ProcessReading r = new ProcessReading();
                r.setBioreactor(b);
                r.setFermentationRun(run);
                r.setParameterType(t);
                r.setUnit(unitFor(t));
                r.setValue(simulate(t, i));
                r.setRecordedAt(ts);
                r.setAnomaly(random.nextDouble() < 0.01);
                r.setSensorTag(b.getCode() + "-" + abbreviate(t));
                readingRepository.save(r);
            }
        }

        ProductionBatch batch = new ProductionBatch();
        batch.setBatchCode("BATCH-" + b.getCode() + "-" + (100 + random.nextInt(900)));
        batch.setFermentationRun(run);
        batch.setProductionLine(b.getProductionLine());
        batch.setStatus(BatchStatus.values()[random.nextInt(BatchStatus.values().length)]);
        batch.setProductName(run.getTargetProduct());
        batch.setPlannedQuantity(10.0 + random.nextInt(90));
        boolean done = batch.getStatus() == BatchStatus.COMPLETED || batch.getStatus() == BatchStatus.RELEASED;
        batch.setActualQuantity(done ? batch.getPlannedQuantity() * (0.75 + random.nextDouble() * 0.2) : null);
        batch.setUnit("kg");
        batch.setYieldPercent(batch.getActualQuantity() != null
                ? Math.round(batch.getActualQuantity() / batch.getPlannedQuantity() * 10000) / 100.0 : null);
        batch.setCreatedBy(operator);
        batch = batchRepository.save(batch);

        String[] qp = {"Purity", "Titer", "Aggregation", "Endotoxin", "pH"};
        for (String p : qp) {
            QualityMeasurement q = new QualityMeasurement();
            q.setProductionBatch(batch);
            q.setFermentationRun(run);
            q.setParameter(p);
            double target = 90 + random.nextInt(9);
            q.setTargetValue(target);
            q.setLowerLimit(target - 5);
            q.setUpperLimit(target + 5);
            q.setMeasuredValue(target - 3 + random.nextInt(6));
            q.setUnit(p.equals("pH") ? "" : "%");
            q.setStatus(q.getMeasuredValue() < q.getLowerLimit() || q.getMeasuredValue() > q.getUpperLimit()
                    ? QualityStatus.FAIL : QualityStatus.PASS);
            q.setMeasuredAt(Instant.now().minus(random.nextInt(72), ChronoUnit.HOURS));
            q.setMeasuredBy("analyst");
            qualityRepository.save(q);
        }

        if (random.nextDouble() < 0.4) {
            ProcessDeviation d = new ProcessDeviation();
            d.setDeviationCode("DEV-" + (1000 + random.nextInt(9000)));
            d.setBioreactor(b);
            d.setFermentationRun(run);
            d.setProductionBatch(batch);
            d.setTitle("Out-of-range " + types[random.nextInt(types.length)].name());
            d.setDescription("Simulated deviation for demo purposes.");
            d.setSeverity(DeviationSeverity.values()[random.nextInt(DeviationSeverity.values().length)]);
            d.setStatus(DeviationStatus.values()[random.nextInt(DeviationStatus.values().length)]);
            d.setDetectedAt(Instant.now().minus(random.nextInt(48), ChronoUnit.HOURS));
            d.setDetectedBy("SYSTEM");
            deviationRepository.save(d);
        }
    }

    private void seedMaterials() {
        String[][] mats = {
                {"MAT-001", "Glucose", "Carbon Source", "kg"},
                {"MAT-002", "Yeast Extract", "Nitrogen Source", "kg"},
                {"MAT-003", "Ammonium Sulfate", "Nitrogen Source", "kg"},
                {"MAT-004", "Antifoam C", "Additive", "L"},
                {"MAT-005", "Sodium Hydroxide", "pH Control", "L"},
                {"MAT-006", "Phosphoric Acid", "pH Control", "L"},
                {"MAT-007", "Trace Element Mix", "Additive", "kg"},
                {"MAT-008", "Soy Peptone", "Nitrogen Source", "kg"},
        };
        for (String[] m : mats) {
            RawMaterial rm = new RawMaterial();
            rm.setMaterialCode(m[0]);
            rm.setName(m[1]);
            rm.setCategory(m[2]);
            rm.setUnit(m[3]);
            rm.setQuantityOnHand(50.0 + random.nextInt(950));
            rm.setReorderLevel(100.0 + random.nextInt(200));
            rm.setLotNumber("LOT-" + (10000 + random.nextInt(89999)));
            rm.setSupplier(List.of("SigmaMillipore", "ThermoFisher", "VWR").get(random.nextInt(3)));
            rm.setExpiryDate(Instant.now().plus(30 + random.nextInt(300), ChronoUnit.DAYS));
            rm.setStorageConditions("2-8 C, dry, protected from light");
            rm.setUnitCost(Math.round((5 + random.nextDouble() * 200) * 100) / 100.0);
            materialRepository.save(rm);
        }
    }

    private void seedEquipment() {
        var facilities = facilityRepository.findAll();
        if (facilities.isEmpty()) return;
        String[] cats = {"Centrifuge", "Chromatography Skid", "Autoclave", "HVAC", "Filtration Unit"};
        for (int i = 1; i <= 8; i++) {
            Equipment e = new Equipment();
            e.setAssetTag("EQ-" + String.format("%04d", i));
            e.setName(cats[random.nextInt(cats.length)] + " " + i);
            e.setCategory(cats[random.nextInt(cats.length)]);
            e.setFacility(facilities.get(random.nextInt(facilities.size())));
            e.setStatus(EquipmentStatus.values()[random.nextInt(EquipmentStatus.values().length)]);
            e.setManufacturer(List.of("GE", "Alfa Laval", "Sartorius").get(random.nextInt(3)));
            e.setModel("M-" + (100 + random.nextInt(900)));
            e.setHealthScore(60 + random.nextInt(40) + random.nextDouble());
            e.setInstallDate(Instant.now().minus(random.nextInt(2000), ChronoUnit.DAYS));
            e.setOperatingHours(500.0 + random.nextInt(9000));
            e.setNextMaintenanceDate(Instant.now().plus(random.nextInt(60) - 10, ChronoUnit.DAYS));
            e = equipmentRepository.save(e);

            if (random.nextBoolean()) {
                EquipmentMaintenance m = new EquipmentMaintenance();
                m.setEquipment(e);
                m.setType(MaintenanceType.values()[random.nextInt(MaintenanceType.values().length)]);
                m.setStatus(MaintenanceStatus.values()[random.nextInt(MaintenanceStatus.values().length)]);
                m.setTitle("Routine " + m.getType().name().toLowerCase() + " for " + e.getName());
                m.setScheduledDate(Instant.now().plus(random.nextInt(30) - 5, ChronoUnit.DAYS));
                maintenanceRepository.save(m);
            }
        }
    }

    private void seedMetrics() {
        var facilities = facilityRepository.findAll();
        for (int d = 29; d >= 0; d--) {
            LocalDate date = LocalDate.now().minusDays(d);
            for (Facility f : facilities) {
                ProductionMetric pm = new ProductionMetric();
                pm.setFacility(f);
                pm.setMetricDate(date);
                int started = 2 + random.nextInt(8);
                int completed = Math.max(0, started - random.nextInt(3));
                pm.setBatchesStarted(started);
                pm.setBatchesCompleted(completed);
                pm.setBatchesRejected(random.nextInt(2));
                pm.setAverageYieldPercent(Math.round((75 + random.nextDouble() * 20) * 100) / 100.0);
                pm.setTotalOutput(Math.round((500 + random.nextDouble() * 2000) * 100) / 100.0);
                pm.setOutputUnit("kg");
                pm.setAvgCycleTimeHours(Math.round((48 + random.nextDouble() * 72) * 100) / 100.0);
                metricRepository.save(pm);
            }
        }
    }

    private String abbreviate(ParameterType t) {
        String n = t.name();
        return n.length() >= 3 ? n.substring(0, 3) : n;
    }

    private String unitFor(ParameterType t) {
        return switch (t) {
            case TEMPERATURE -> "C";
            case PH -> "pH";
            case DISSOLVED_OXYGEN -> "%";
            case AGITATION_SPEED -> "rpm";
            case PRESSURE -> "bar";
            case FOAM -> "mm";
            case CO2 -> "%";
            case OTHER -> "";
        };
    }

    private double targetFor(ParameterType t) {
        return switch (t) {
            case TEMPERATURE -> 37.0;
            case PH -> 7.0;
            case DISSOLVED_OXYGEN -> 40.0;
            case AGITATION_SPEED -> 250.0;
            case PRESSURE -> 1.2;
            case FOAM -> 5.0;
            case CO2 -> 5.0;
            case OTHER -> 1.0;
        };
    }

    private double simulate(ParameterType t, long step) {
        double target = targetFor(t);
        double noise = (random.nextDouble() - 0.5) * target * 0.04;
        double drift = Math.sin(step / 10.0) * target * 0.02;
        return Math.round((target + noise + drift) * 1000) / 1000.0;
    }
}
