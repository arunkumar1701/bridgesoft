package com.bridgesoft.controller;

import com.bridgesoft.entity.User;
import com.bridgesoft.entity.UserDashboard;
import com.bridgesoft.repository.UserDashboardRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Per-user dashboard management.
 * Each user can only access and mutate their own dashboards.
 */
@RestController
@RequestMapping("/api/user/dashboards")
public class UserDashboardController {

    private final UserDashboardRepository dashboardRepository;

    public UserDashboardController(UserDashboardRepository dashboardRepository) {
        this.dashboardRepository = dashboardRepository;
    }

    private User currentUser() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /** GET /api/user/dashboards — list all dashboards for the current user */
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list() {
        User user = currentUser();
        List<UserDashboard> dashboards = dashboardRepository.findByOwnerOrderBySortOrderAsc(user);
        List<Map<String, Object>> result = dashboards.stream().map(this::toMap).toList();
        return ResponseEntity.ok(result);
    }

    /** POST /api/user/dashboards — create a new dashboard */
    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, String> body) {
        User user = currentUser();
        String name = body.getOrDefault("name", "My Dashboard").trim();
        if (name.isEmpty()) return ResponseEntity.badRequest().build();

        UserDashboard dashboard = new UserDashboard();
        dashboard.setOwner(user);
        dashboard.setName(name);
        dashboard.setDescription(body.getOrDefault("description", ""));
        dashboard.setWidgetConfig(body.getOrDefault("widgetConfig", "[]"));
        dashboard.setSortOrder((int) dashboardRepository.countByOwner(user));

        UserDashboard saved = dashboardRepository.save(dashboard);
        return ResponseEntity.status(HttpStatus.CREATED).body(toMap(saved));
    }

    /** GET /api/user/dashboards/{id} — get a single dashboard (own only) */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable UUID id) {
        return dashboardRepository.findByIdAndOwner(id, currentUser())
            .map(d -> ResponseEntity.ok(toMap(d)))
            .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    /** PUT /api/user/dashboards/{id} — rename or update widget config */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@PathVariable UUID id,
                                                       @RequestBody Map<String, String> body) {
        return dashboardRepository.findByIdAndOwner(id, currentUser()).map(d -> {
            if (body.containsKey("name") && !body.get("name").isBlank()) {
                d.setName(body.get("name").trim());
            }
            if (body.containsKey("description")) d.setDescription(body.get("description"));
            if (body.containsKey("widgetConfig"))  d.setWidgetConfig(body.get("widgetConfig"));
            return ResponseEntity.ok(toMap(dashboardRepository.save(d)));
        }).orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    /** DELETE /api/user/dashboards/{id} — delete (own only) */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        return dashboardRepository.findByIdAndOwner(id, currentUser()).map(d -> {
            dashboardRepository.delete(d);
            return ResponseEntity.ok().<Void>build();
        }).orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    /**
     * PATCH /api/user/dashboards/reorder
     * Body: { "order": ["id1", "id2", "id3"] }
     * Persists the new sort order for all of the current user's dashboards.
     */
    @PatchMapping("/reorder")
    public ResponseEntity<Void> reorder(@RequestBody Map<String, List<String>> body) {
        User user = currentUser();
        List<String> order = body.get("order");
        if (order == null) return ResponseEntity.badRequest().build();

        List<UserDashboard> all = dashboardRepository.findByOwnerOrderBySortOrderAsc(user);
        for (int i = 0; i < order.size(); i++) {
            final int idx = i;
            final String idStr = order.get(i);
            all.stream()
               .filter(d -> d.getId().toString().equals(idStr))
               .findFirst()
               .ifPresent(d -> d.setSortOrder(idx));
        }
        dashboardRepository.saveAll(all);
        return ResponseEntity.ok().build();
    }

    private Map<String, Object> toMap(UserDashboard d) {
        return Map.of(
            "id", d.getId().toString(),
            "name", d.getName(),
            "description", d.getDescription() != null ? d.getDescription() : "",
            "widgetConfig", d.getWidgetConfig() != null ? d.getWidgetConfig() : "[]",
            "sortOrder", d.getSortOrder(),
            "createdAt", d.getCreatedAt().toString(),
            "updatedAt", d.getUpdatedAt().toString()
        );
    }
}
