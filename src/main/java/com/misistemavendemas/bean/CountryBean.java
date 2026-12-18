package com.misistemavendemas.bean;

import com.google.gson.Gson;
import com.misistemavendemas.clases.countries.Countries;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import jakarta.annotation.PostConstruct;

/**
 *
 * @author AtahualpaCreativo
 */
@Named(value = "countryBean")
@ViewScoped
public class CountryBean implements Serializable {
    private List<Countries> countries;

    // A method to fetch and populate the list of countries
    @PostConstruct
    public void init() {
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://restcountries.com/v3.1/all?fields=name,flags,idd,translations"))
                .build();
            
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            
            String respuesta = response.body();
            Gson gson = new Gson();
            Countries[] countriesArray = gson.fromJson(respuesta, Countries[].class);
            this.countries = Arrays.stream(countriesArray)
                .sorted(Comparator.comparing(country -> country.getTranslations().getSpa().getCommon()))
                .collect(Collectors.toList());
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Getter for the countries list
    public List<Countries> getCountries() {
        return countries;
    }
}
