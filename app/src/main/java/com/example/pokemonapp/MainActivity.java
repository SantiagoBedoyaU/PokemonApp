package com.example.pokemonapp;  // ajusta con tu paquete

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pokemonapp.adapters.PokemonAdapter;
import com.example.pokemonapp.models.Pokemon;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import cafsoft.foundation.HTTPURLResponse;
import cafsoft.foundation.URLComponents;
import cafsoft.foundation.URLRequest;
import cafsoft.foundation.URLSession;

public class MainActivity extends AppCompatActivity {

    private RecyclerView rvPokemonList;
    private PokemonAdapter adapter;
    private List<Pokemon> pokemonList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        rvPokemonList = findViewById(R.id.rvPokemonList);
        rvPokemonList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PokemonAdapter(pokemonList, new PokemonAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Pokemon pokemon) {
                // lanzar DetailActivity con el pokemon seleccionado
                Intent intent = new Intent(MainActivity.this, DetailActivity.class);
                intent.putExtra(DetailActivity.EXTRA_POKEMON, pokemon);
                startActivity(intent);
            }
        });
        rvPokemonList.setAdapter(adapter);
        this.fetchPokemon();
    }

    protected void fetchPokemon() {
        // Initialize URLComponents
        var components = new URLComponents();
        components.setScheme("https");
        components.setHost("pokeapi.co/api/v2");
        components.setPath("/pokemon");

        // Generate the URL from the components
        var url = components.getURL();

        // Create URLRequest (GET)
        var request = new URLRequest(url);

        // Get Default URLSession
        var session = URLSession.getShared();

        // Create a URLSessionTask (network task) for the request
        var task = session.dataTask(request, (data, response, error) -> {

            // Handle general errors
            if (error != null){
                // Network error
                return;
            }

            // Verify that the response is an HTTPURLResponse object
            if (response instanceof HTTPURLResponse) {
                var httpResponse = (HTTPURLResponse) response;

                // Check the status code
                if (httpResponse.getStatusCode() == 200) {
                    // Process the received data
                    if (data != null) {
                        String jsonString = data.toText();
                        try {
                            JSONObject json = new JSONObject(jsonString);
                            JSONArray results = json.getJSONArray("results");

                            List<Pokemon> tempList = new ArrayList<>();

                            for (int i = 0; i < results.length(); i++) {
                                JSONObject obj = results.getJSONObject(i);
                                String name = obj.getString("name");
                                String urlPokemon = obj.getString("url");

                                tempList.add(new Pokemon(name, urlPokemon));
                            }

                            runOnUiThread(() -> {
                                pokemonList.clear();
                                pokemonList.addAll(tempList);
                                adapter.notifyDataSetChanged();
                            });
                        }catch(JSONException e) {

                        }
                    }
                } else {
                    // Status code is not equals to 200
                }
            }
        });

        // Start the task
        task.resume();
    }

}
