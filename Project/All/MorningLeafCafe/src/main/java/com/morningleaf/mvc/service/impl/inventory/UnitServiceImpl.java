package com.morningleaf.mvc.service.impl.inventory;

import com.morningleaf.mvc.dto.inventory.request.UnitConversionLineDTO;
import com.morningleaf.mvc.dto.inventory.request.UnitDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.inventory.Unit;
import com.morningleaf.mvc.entity.inventory.UnitConversion;
import com.morningleaf.mvc.entity.inventory.UnitType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.inventory.IngredientRepository;
import com.morningleaf.mvc.repository.inventory.UnitConversionRepository;
import com.morningleaf.mvc.repository.inventory.UnitRepository;
import com.morningleaf.mvc.service.inventory.UnitService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class UnitServiceImpl implements UnitService {

    private static final int FACTOR_SCALE = 6;
    private static final MathContext MC = new MathContext(15, RoundingMode.HALF_UP);
    private static final BigDecimal RELATIVE_TOLERANCE = new BigDecimal("0.0005");

    private final UnitRepository unitRepository;
    private final UnitConversionRepository conversionRepository;
    private final IngredientRepository ingredientRepository;

    public UnitServiceImpl(UnitRepository unitRepository,
                           UnitConversionRepository conversionRepository,
                           IngredientRepository ingredientRepository) {
        this.unitRepository = unitRepository;
        this.conversionRepository = conversionRepository;
        this.ingredientRepository = ingredientRepository;
    }

    @Override
    public List<Unit> findAll() {
        return unitRepository.findAllByOrderByUnitIdDesc();
    }

    @Override
    public List<Unit> findActive() {
        return unitRepository.findByActiveTrueOrderByUnitNameAsc();
    }

    @Override
    public Unit getById(Integer id) {
        if (id == null) {
            throw new NotFoundException("Unit not found");
        }
        return unitRepository.findById(id).orElseThrow(() -> new NotFoundException("Unit not found"));
    }

    @Override
    @Transactional
    public Unit save(Account admin, UnitDTO dto) {
        requireAdmin(admin);
        if (dto == null || dto.getUnitName() == null || dto.getUnitName().isBlank()
                || dto.getSymbol() == null || dto.getSymbol().isBlank()
                || dto.getUnitType() == null) {
            throw new BusinessException("Unit name, symbol, and unit type are required");
        }

        Integer id = dto.getUnitId();
        boolean nameExists = id == null
                ? unitRepository.existsByUnitNameIgnoreCase(dto.getUnitName())
                : unitRepository.existsByUnitNameIgnoreCaseAndUnitIdNot(dto.getUnitName(), id);
        if (nameExists) {
            throw new BusinessException("Unit name already exists: " + dto.getUnitName());
        }

        boolean symbolExists = id == null
                ? unitRepository.existsBySymbolIgnoreCase(dto.getSymbol())
                : unitRepository.existsBySymbolIgnoreCaseAndUnitIdNot(dto.getSymbol(), id);
        if (symbolExists) {
            throw new BusinessException("Unit symbol already exists: " + dto.getSymbol());
        }

        Unit unit = id == null ? new Unit() : getById(id);
        unit.setUnitName(dto.getUnitName());
        unit.setSymbol(dto.getSymbol());
        unit.setUnitType(dto.getUnitType());

        // Validate and parse submitted N-N conversion lines before mutating DB
        List<UnitConversionLineDTO> rawLines = dto.getConversions() == null ? List.of() : dto.getConversions();
        List<PendingEdge> pendingEdges = new ArrayList<>();
        Set<Integer> seenTargets = new HashSet<>();

        for (UnitConversionLineDTO line : rawLines) {
            if (line == null || (line.getTargetUnitId() == null && line.getFactor() == null)) {
                continue;
            }
            if (line.getTargetUnitId() == null) {
                throw new BusinessException("Please choose a target unit for every conversion rule");
            }
            if (line.getFactor() == null || line.getFactor().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("Conversion factor must be greater than 0");
            }
            // Tier 1: block self-conversion and duplicate pairs
            if (id != null && Objects.equals(line.getTargetUnitId(), id)) {
                throw new BusinessException("A unit cannot be converted to itself");
            }
            Unit target = getById(line.getTargetUnitId());
            if (!target.isActive()) {
                throw new BusinessException("Target unit '" + target.getUnitName() + "' must be active");
            }
            if (!seenTargets.add(target.getUnitId())) {
                throw new BusinessException("Duplicate conversion rule for target unit: " + target.getUnitName());
            }
            // Tier 2: immediate physical type check
            if (unit.getUnitType().isPhysical() && target.getUnitType().isPhysical()
                    && unit.getUnitType() != target.getUnitType()) {
                throw new BusinessException("Cannot convert between incompatible unit types: "
                        + unit.getUnitType().getLabel() + " (" + unit.getSymbol() + ") and "
                        + target.getUnitType().getLabel() + " (" + target.getSymbol() + ")");
            }
            BigDecimal scaledFactor = line.getFactor().setScale(FACTOR_SCALE, RoundingMode.HALF_UP);
            if (scaledFactor.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("Conversion factor is too small (must be at least 0.000001)");
            }
            pendingEdges.add(new PendingEdge(target, scaledFactor));
        }

        // Save unit first to ensure unitId exists for graph checks & foreign keys
        Unit saved = unitRepository.saveAndFlush(unit);

        // Build candidate graph from all existing edges NOT incident to saved
        Map<Integer, Unit> unitById = new HashMap<>();
        for (Unit u : unitRepository.findAll()) {
            unitById.put(u.getUnitId(), u);
        }
        unitById.put(saved.getUnitId(), saved);

        Map<Integer, List<GraphEdge>> graph = new HashMap<>();
        for (UnitConversion existing : conversionRepository.findAll()) {
            Integer fId = existing.getFromUnit().getUnitId();
            Integer tId = existing.getToUnit().getUnitId();
            if (Objects.equals(fId, saved.getUnitId()) || Objects.equals(tId, saved.getUnitId())) {
                continue; // will be replaced by pendingEdges
            }
            addUndirectedEdge(graph, fId, tId, existing.getFactor());
        }

        // Validate each pending edge against the growing candidate graph (Tier 2 transitive + Tier 3 consistency)
        for (PendingEdge edge : pendingEdges) {
            Integer uId = saved.getUnitId();
            Integer vId = edge.target.getUnitId();

            // Tier 2 transitive: combining u's component and v's component must not mix two physical dimensions
            Set<UnitType> physicalTypes = EnumSet.noneOf(UnitType.class);
            collectPhysicalTypes(graph, unitById, uId, physicalTypes);
            collectPhysicalTypes(graph, unitById, vId, physicalTypes);
            if (physicalTypes.size() > 1) {
                String labels = physicalTypes.stream().map(UnitType::getLabel).collect(Collectors.joining(" & "));
                throw new BusinessException("Incompatible conversion chain: linking " + saved.getSymbol()
                        + " and " + edge.target.getSymbol() + " would mix " + labels + " units");
            }

            // Tier 3 transitive consistency: if a path u -> v already exists, factor must match mathematically
            BigDecimal existingRatio = findPathRatio(graph, uId, vId);
            if (existingRatio != null) {
                BigDecimal diff = edge.factor.subtract(existingRatio).abs();
                BigDecimal rel = diff.divide(existingRatio.max(new BigDecimal("0.000001")), MC);
                if (rel.compareTo(RELATIVE_TOLERANCE) > 0) {
                    throw new BusinessException("Conversion conflict: existing rules already imply 1 "
                            + saved.getSymbol() + " = " + formatNumber(existingRatio) + " " + edge.target.getSymbol()
                            + " (you entered " + formatNumber(edge.factor) + " " + edge.target.getSymbol() + ")");
                }
            }

            addUndirectedEdge(graph, uId, vId, edge.factor);
        }

        // Persist: replace direct edges incident to saved
        conversionRepository.deleteByFromUnitOrToUnit(saved, saved);
        conversionRepository.flush();

        List<UnitConversion> toInsert = new ArrayList<>();
        for (PendingEdge edge : pendingEdges) {
            UnitConversion uc = new UnitConversion();
            uc.setFromUnit(saved);
            uc.setToUnit(edge.target);
            uc.setFactor(edge.factor);
            toInsert.add(uc);
        }
        conversionRepository.saveAll(toInsert);

        return saved;
    }

    @Override
    @Transactional
    public void toggleActive(Account admin, Integer unitId) {
        requireAdmin(admin);
        Unit unit = getById(unitId);
        if (unit.isActive() && ingredientRepository.existsByBaseUnitAndActiveTrue(unit)) {
            throw new BusinessException("Cannot hide unit '" + unit.getUnitName() + "' while active ingredients use it as their base unit");
        }
        unit.setActive(!unit.isActive());
        unitRepository.save(unit);
    }

    @Override
    public UnitDTO toDto(Unit unit) {
        UnitDTO dto = new UnitDTO();
        dto.setUnitId(unit.getUnitId());
        dto.setUnitName(unit.getUnitName());
        dto.setSymbol(unit.getSymbol());
        dto.setUnitType(unit.getUnitType());

        List<UnitConversionLineDTO> lines = new ArrayList<>();
        for (UnitConversion uc : conversionRepository.findByFromUnitOrToUnitOrderByConversionIdAsc(unit, unit)) {
            UnitConversionLineDTO line = new UnitConversionLineDTO();
            if (Objects.equals(uc.getFromUnit().getUnitId(), unit.getUnitId())) {
                line.setTargetUnitId(uc.getToUnit().getUnitId());
                line.setFactor(uc.getFactor().stripTrailingZeros());
            } else {
                line.setTargetUnitId(uc.getFromUnit().getUnitId());
                BigDecimal inverse = BigDecimal.ONE.divide(uc.getFactor(), FACTOR_SCALE, RoundingMode.HALF_UP);
                line.setFactor(inverse.stripTrailingZeros());
            }
            lines.add(line);
        }
        dto.setConversions(lines);
        return dto;
    }

    @Override
    public Map<Integer, List<String>> findConversionLabelsByUnit() {
        Map<Integer, List<String>> result = new HashMap<>();
        for (UnitConversion uc : conversionRepository.findAll()) {
            Unit f = uc.getFromUnit();
            Unit t = uc.getToUnit();
            String forward = "1 " + f.getSymbol() + " = " + formatNumber(uc.getFactor()) + " " + t.getSymbol();
            result.computeIfAbsent(f.getUnitId(), k -> new ArrayList<>()).add(forward);

            BigDecimal inv = BigDecimal.ONE.divide(uc.getFactor(), FACTOR_SCALE, RoundingMode.HALF_UP);
            String reverse = "1 " + t.getSymbol() + " = " + formatNumber(inv) + " " + f.getSymbol();
            result.computeIfAbsent(t.getUnitId(), k -> new ArrayList<>()).add(reverse);
        }
        return result;
    }

    @Override
    public Map<Unit, BigDecimal> findReachableFactorsToBase(Unit targetBase) {
        if (targetBase == null) {
            return Map.of();
        }
        Map<Integer, Unit> activeUnits = new HashMap<>();
        for (Unit u : unitRepository.findByActiveTrueOrderByUnitNameAsc()) {
            activeUnits.put(u.getUnitId(), u);
        }
        activeUnits.put(targetBase.getUnitId(), targetBase);

        Map<Integer, List<GraphEdge>> graph = new HashMap<>();
        for (UnitConversion uc : conversionRepository.findAll()) {
            Integer fId = uc.getFromUnit().getUnitId();
            Integer tId = uc.getToUnit().getUnitId();
            if (activeUnits.containsKey(fId) && activeUnits.containsKey(tId)) {
                addUndirectedEdge(graph, fId, tId, uc.getFactor());
            }
        }

        // BFS from targetBase: compute ratio(targetBase -> u), then invert to get factor(u -> targetBase)
        Map<Integer, BigDecimal> fromBaseRatio = new HashMap<>();
        Queue<Integer> queue = new ArrayDeque<>();
        fromBaseRatio.put(targetBase.getUnitId(), BigDecimal.ONE);
        queue.add(targetBase.getUnitId());

        while (!queue.isEmpty()) {
            Integer cur = queue.poll();
            BigDecimal curRatio = fromBaseRatio.get(cur);
            for (GraphEdge e : graph.getOrDefault(cur, List.of())) {
                if (!fromBaseRatio.containsKey(e.toId)) {
                    fromBaseRatio.put(e.toId, curRatio.multiply(e.factor, MC));
                    queue.add(e.toId);
                }
            }
        }

        List<Unit> reachable = new ArrayList<>();
        for (Integer uid : fromBaseRatio.keySet()) {
            Unit u = activeUnits.get(uid);
            if (u != null && (u.isActive() || Objects.equals(u.getUnitId(), targetBase.getUnitId()))) {
                reachable.add(u);
            }
        }
        reachable.sort(Comparator.comparing((Unit u) -> !Objects.equals(u.getUnitId(), targetBase.getUnitId()))
                .thenComparing(Unit::getUnitName));

        Map<Unit, BigDecimal> factors = new LinkedHashMap<>();
        for (Unit u : reachable) {
            BigDecimal ratioFromBase = fromBaseRatio.get(u.getUnitId());
            BigDecimal factorToBase = BigDecimal.ONE.divide(ratioFromBase, FACTOR_SCALE, RoundingMode.HALF_UP);
            factors.put(u, factorToBase);
        }
        return factors;
    }

    @Override
    public BigDecimal convert(BigDecimal quantity, Unit from, Unit to) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Quantity must be 0 or greater");
        }
        if (from == null || to == null) {
            throw new BusinessException("Both source and target units are required");
        }
        if (Objects.equals(from.getUnitId(), to.getUnitId())) {
            return quantity.setScale(FACTOR_SCALE, RoundingMode.HALF_UP);
        }

        Map<Integer, List<GraphEdge>> graph = new HashMap<>();
        for (UnitConversion uc : conversionRepository.findAll()) {
            addUndirectedEdge(graph, uc.getFromUnit().getUnitId(), uc.getToUnit().getUnitId(), uc.getFactor());
        }
        BigDecimal ratio = findPathRatio(graph, from.getUnitId(), to.getUnitId());
        if (ratio == null) {
            throw new BusinessException("No valid conversion path exists between "
                    + from.getSymbol() + " and " + to.getSymbol());
        }
        return quantity.multiply(ratio, MC).setScale(FACTOR_SCALE, RoundingMode.HALF_UP);
    }

    private static void addUndirectedEdge(Map<Integer, List<GraphEdge>> graph, Integer fromId, Integer toId, BigDecimal factor) {
        graph.computeIfAbsent(fromId, k -> new ArrayList<>()).add(new GraphEdge(toId, factor));
        BigDecimal inverse = BigDecimal.ONE.divide(factor, MC);
        graph.computeIfAbsent(toId, k -> new ArrayList<>()).add(new GraphEdge(fromId, inverse));
    }

    private static BigDecimal findPathRatio(Map<Integer, List<GraphEdge>> graph, Integer startId, Integer endId) {
        if (Objects.equals(startId, endId)) {
            return BigDecimal.ONE;
        }
        Map<Integer, BigDecimal> visited = new HashMap<>();
        Queue<Integer> queue = new ArrayDeque<>();
        visited.put(startId, BigDecimal.ONE);
        queue.add(startId);

        while (!queue.isEmpty()) {
            Integer cur = queue.poll();
            BigDecimal curRatio = visited.get(cur);
            for (GraphEdge e : graph.getOrDefault(cur, List.of())) {
                if (!visited.containsKey(e.toId)) {
                    BigDecimal nextRatio = curRatio.multiply(e.factor, MC);
                    if (Objects.equals(e.toId, endId)) {
                        return nextRatio;
                    }
                    visited.put(e.toId, nextRatio);
                    queue.add(e.toId);
                }
            }
        }
        return null;
    }

    private static void collectPhysicalTypes(Map<Integer, List<GraphEdge>> graph,
                                             Map<Integer, Unit> unitById,
                                             Integer startId,
                                             Set<UnitType> out) {
        Set<Integer> visited = new HashSet<>();
        Queue<Integer> queue = new ArrayDeque<>();
        visited.add(startId);
        queue.add(startId);

        while (!queue.isEmpty()) {
            Integer cur = queue.poll();
            Unit u = unitById.get(cur);
            if (u != null && u.getUnitType() != null && u.getUnitType().isPhysical()) {
                out.add(u.getUnitType());
            }
            for (GraphEdge e : graph.getOrDefault(cur, List.of())) {
                if (visited.add(e.toId)) {
                    queue.add(e.toId);
                }
            }
        }
    }

    private static String formatNumber(BigDecimal val) {
        return val.setScale(FACTOR_SCALE, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private static void requireAdmin(Account admin) {
        if (admin == null || admin.getRole() != Role.ADMIN || admin.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("Only an active admin can manage units");
        }
    }

    private record PendingEdge(Unit target, BigDecimal factor) { }

    private record GraphEdge(Integer toId, BigDecimal factor) { }
}
