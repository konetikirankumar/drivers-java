package com.neo4j.app;

import java.util.Map;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.QueryConfig;
import org.neo4j.driver.RoutingControl;

public class App {
    public static void main(String[] args) {
        AppProperties.loadProperties();

        try (var driver = GraphDatabase.driver(
                System.getProperty("NEO4J_URI"),
                AuthTokens.basic(
                        System.getProperty("NEO4J_USERNAME"),
                        System.getProperty("NEO4J_PASSWORD")))) {

            driver.verifyConnectivity();

            final String personCypher = """
                    MATCH (person:Person {name: $name})
                    RETURN person
                    """;
            final String name = "Tom Hanks";

            var person = driver.executableQuery(personCypher)
                    .withParameters(Map.of("name", name))
                    .withConfig(QueryConfig.builder()
                            .withRouting(RoutingControl.READ)
                            .withDatabase(System.getProperty("NEO4J_DATABASE", "neo4j"))
                            .build())
                    .execute()
                    .records()
                    .stream()
                    .map(record -> record.get("person").as(Person.class))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Person not found"));

            System.out.println(person);

            final String movieCypher = """
                    MATCH (movie:Movie)
                    LIMIT 1
                    RETURN movie {
                        .*,
                        actors: COLLECT {
                            MATCH (actor:Person)-[:ACTED_IN]->(movie)
                            RETURN actor
                        }
                    } AS movie
                    """;

            var movie = driver.executableQuery(movieCypher)
                    .withConfig(QueryConfig.builder()
                            .withRouting(RoutingControl.READ)
                            .withDatabase(System.getProperty("NEO4J_DATABASE", "neo4j"))
                            .build())
                    .execute()
                    .records()
                    .stream()
                    .map(record -> record.get("movie").as(Movie.class))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("No movie found"));

            System.out.println(movie);
        }
    }
}
