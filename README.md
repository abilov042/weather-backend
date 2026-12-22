# weather-backend

Spring Boot service that returns the current weather for a city, using [Open-Meteo](https://open-meteo.com).
Requirements and design live in the `weather-spec` repository.

Requires JDK 25.

```
./gradlew build     # compile and run all tests; no network access to Open-Meteo needed
./gradlew bootRun   # start on http://localhost:8080
```

Example: `http://localhost:8080/api/v1/weather/current?city=Gəncə`

Open-Meteo addresses and the time limit per call are set in `src/main/resources/application.yaml`.

## API contract

`src/test/resources/weather-api.yaml` is a copy of `contracts/weather-api.yaml` from `weather-spec`, and the tests check
every response against it. When the contract changes, change it in `weather-spec` first and copy it here.
