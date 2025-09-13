package com.example.pokemonapp;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.pokemonapp.models.Pokemon;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.URL;

import cafsoft.foundation.HTTPURLResponse;
import cafsoft.foundation.URLComponents;
import cafsoft.foundation.URLQueryItem;
import cafsoft.foundation.URLRequest;
import cafsoft.foundation.URLSession;

public class DetailActivity extends AppCompatActivity {

    public static final String EXTRA_POKEMON = "extra_pokemon";

    private TextView tvDetailName;
    private ImageView ivPokemonImage;
    private TextView tvDetailId;
    private LinearLayout statsContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        tvDetailName = findViewById(R.id.tvDetailName);
        ivPokemonImage = findViewById(R.id.ivPokemonImage);
        tvDetailId = findViewById(R.id.tvDetailId);
        statsContainer = findViewById(R.id.statsContainer);

        Pokemon pokemon = getIntent().getParcelableExtra(EXTRA_POKEMON);
        if (pokemon != null) {
            tvDetailName.setText(pokemon.getName());
            fetchPokemon(pokemon.getUrl());
        } else {
            Toast.makeText(this, "No se recibió Pokémon", Toast.LENGTH_SHORT).show();
        }
    }

    protected void fetchPokemon(String urlParam) {
        // Construir componentes de URL a partir de la URL pasada
        URLComponents components;
        try {
            java.net.URL parsed = new java.net.URL(urlParam);
            String scheme = parsed.getProtocol();   // "https"
            String host = parsed.getHost();         // "pokeapi.co"
            String path = parsed.getPath();         // "/api/v2/pokemon/1/"
            String query = parsed.getQuery();       // posiblemente null

            components = new URLComponents();
            components.setScheme(scheme);
            components.setHost(host);
            components.setPath(path);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "URL inválida: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        }

        var url = components.getURL();
        var request = new URLRequest(url);
        var session = URLSession.getShared();

        session.dataTask(request, (data, response, error) -> {
            // revisar errores de red
            if (error != null) {
                runOnUiThread(() -> {
                    Toast.makeText(DetailActivity.this, "Error de conexión: ", Toast.LENGTH_SHORT).show();
                });
                return;
            }

            if (response instanceof HTTPURLResponse) {
                var httpResponse = (HTTPURLResponse) response;
                int status = httpResponse.getStatusCode();
                if (status == 200) {
                    if (data != null) {
                        String jsonString = data.toText();
                        try {
                            JSONObject json = new JSONObject(jsonString);
                            // Obtener datos que quieras, por ejemplo nombre
                            String name = json.optString("name", "—");
                            // Id
                            int id = json.optInt("id", -1);

                            // Obtener la imagen del sprite
                            JSONObject sprites = json.optJSONObject("sprites");
                            String imageUrl;
                            if (sprites != null) {
                                // front_default es una buena opción
                                imageUrl = sprites.optString("front_default", null);
                            } else {
                                imageUrl = null;
                            }

                            // Obtener stats
                            JSONArray statsArray = json.optJSONArray("stats");

                            runOnUiThread(() -> {
                                tvDetailName.setText(name);
                                if (id != -1) {
                                    tvDetailId.setText("ID: " + id);
                                }
                                if (imageUrl != null) {
                                    // cargar imagen asincrónicamente
                                    new LoadImageTask(ivPokemonImage).execute(imageUrl);
                                }
                                // limpiar contenedor de stats
                                statsContainer.removeAllViews();
                                if (statsArray != null) {
                                    for (int i = 0; i < statsArray.length(); i++) {
                                        JSONObject statObj = statsArray.optJSONObject(i);
                                        if (statObj != null) {
                                            int baseStat = statObj.optInt("base_stat", 0);
                                            JSONObject statInner = statObj.optJSONObject("stat");
                                            String statName = "-";
                                            if (statInner != null) {
                                                statName = statInner.optString("name", "-");
                                            }

                                            // Crear una fila para mostrar el stat
                                            TextView tv = new TextView(DetailActivity.this);
                                            tv.setText(statName + ": " + baseStat);
                                            tv.setTextSize(16f);
                                            // opcional: márgenes
                                            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                                    LinearLayout.LayoutParams.WRAP_CONTENT,
                                                    LinearLayout.LayoutParams.WRAP_CONTENT
                                            );
                                            lp.setMargins(0, 8, 0, 8);
                                            tv.setLayoutParams(lp);
                                            statsContainer.addView(tv);
                                        }
                                    }
                                }
                            });

                        } catch (JSONException je) {
                            je.printStackTrace();
                            runOnUiThread(() -> {
                                Toast.makeText(DetailActivity.this, "Error parseando detalle", Toast.LENGTH_SHORT).show();
                            });
                        }
                    } else {
                        runOnUiThread(() -> {
                            Toast.makeText(DetailActivity.this, "Respuesta vacía", Toast.LENGTH_SHORT).show();
                        });
                    }
                } else {
                    runOnUiThread(() -> {
                        Toast.makeText(DetailActivity.this, "Error HTTP: " + status, Toast.LENGTH_SHORT).show();
                    });
                }
            } else {
                runOnUiThread(() -> {
                    Toast.makeText(DetailActivity.this, "Respuesta no válida", Toast.LENGTH_SHORT).show();
                });
            }
        }).resume();
    }

    // Tarea para cargar imagen desde URL en un ImageView
    private static class LoadImageTask extends AsyncTask<String, Void, Bitmap> {
        private ImageView imageView;

        public LoadImageTask(ImageView iv) {
            imageView = iv;
        }

        @Override
        protected Bitmap doInBackground(String... strings) {
            String urlStr = strings[0];
            try {
                InputStream in = new URL(urlStr).openStream();
                Bitmap bmp = BitmapFactory.decodeStream(in);
                in.close();
                return bmp;
            } catch (Exception e) {
                e.printStackTrace();
            }
            return null;
        }

        @Override
        protected void onPostExecute(Bitmap bitmap) {
            if (bitmap != null) {
                imageView.setImageBitmap(bitmap);
            }
        }
    }
}
