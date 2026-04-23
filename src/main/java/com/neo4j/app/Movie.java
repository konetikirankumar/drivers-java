package com.neo4j.app;

import java.util.List;

public record Movie(String id, String title, List<Person> actors) {
}
