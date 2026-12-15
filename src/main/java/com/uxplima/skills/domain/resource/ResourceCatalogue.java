package com.uxplima.skills.domain.resource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class ResourceCatalogue {

    private static final ResourceCatalogue EMPTY = new ResourceCatalogue(Map.of(), List.of());

    private final Map<ResourceId, Resource> byId;

    private final List<String> problems;

    private ResourceCatalogue(Map<ResourceId, Resource> byId, List<String> problems) {
        this.byId = byId;
        this.problems = problems;
    }

    public static ResourceCatalogue empty() {
        return EMPTY;
    }

    public static ResourceCatalogue of(List<Resource> resources, List<String> problems) {
        Objects.requireNonNull(resources, "resources");
        Objects.requireNonNull(problems, "problems");
        Map<ResourceId, Resource> byId = new LinkedHashMap<>();
        List<String> found = new ArrayList<>(problems);
        for (Resource resource : resources) {
            Resource clash = byId.put(resource.id(), resource);
            if (clash != null) {
                found.add("two files declare the resource " + resource.id() + ", and the later one is used");
            }
        }
        return new ResourceCatalogue(Map.copyOf(byId), List.copyOf(found));
    }

    public Optional<Resource> find(ResourceId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(byId.get(id));
    }

    public List<Resource> enabled() {
        List<Resource> live = new ArrayList<>();
        for (Resource resource : byId.values()) {
            if (resource.enabled()) {
                live.add(resource);
            }
        }
        return List.copyOf(live);
    }

    public List<Resource> all() {
        return List.copyOf(byId.values());
    }

    public boolean isEmpty() {
        return enabled().isEmpty();
    }

    public List<String> problems() {
        return problems;
    }
}
