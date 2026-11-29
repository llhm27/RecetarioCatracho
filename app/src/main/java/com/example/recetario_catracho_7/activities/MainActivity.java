package com.example.recetario_catracho_7.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.recetario_catracho_7.BuildConfig;
import com.example.recetario_catracho_7.R;
import com.example.recetario_catracho_7.adapters.RecetasAdapter;
import com.example.recetario_catracho_7.models.CategoriaDto;
import com.example.recetario_catracho_7.models.RecetaListaDto;
import com.example.recetario_catracho_7.models.ResultadoPaginado;
import com.example.recetario_catracho_7.repository.RecetaRepository;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final long DEMORA_BUSQUEDA_MS = 300;

    private EditText etSearch;
    private Spinner spinnerCategorias;
    private RecyclerView recyclerViewRecetas;
    private SwipeRefreshLayout swipeRefresh;
    private TextView tvEmpty, tvError;
    private View errorContainer;
    private ProgressBar progressBar;
    private FloatingActionButton fabAgregar;

    private RecetaRepository repository;
    private RecetasAdapter adapter;
    private ArrayAdapter<CategoriaDto> spinnerAdapter;
    private final List<CategoriaDto> categoriasList = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable buscarConDemora = this::cargarRecetas;

    private String currentSearch = null;
    private Integer selectedCategoriaId = null;
    private boolean actualizandoCategorias = false;
    private boolean recargarAlVolver = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Log.d("API_CONFIG", ">>> MainActivity iniciada. API_BASE_URL = " + BuildConfig.API_BASE_URL);

        repository = new RecetaRepository();
        etSearch = findViewById(R.id.etSearch);
        spinnerCategorias = findViewById(R.id.spinnerCategorias);
        recyclerViewRecetas = findViewById(R.id.recyclerViewRecetas);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);
        errorContainer = findViewById(R.id.errorContainer);
        tvError = findViewById(R.id.tvError);
        fabAgregar = findViewById(R.id.fabAgregar);

        recyclerViewRecetas.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RecetasAdapter(receta -> {
            recargarAlVolver = true;
            Intent intent = new Intent(MainActivity.this, DetalleActivity.class);
            intent.putExtra("RECETA_ID", receta.getId());
            startActivity(intent);
        });
        recyclerViewRecetas.setAdapter(adapter);
        swipeRefresh.setOnRefreshListener(this::cargarDatos);
        fabAgregar.setOnClickListener(v -> {
            recargarAlVolver = true;
            startActivity(new Intent(MainActivity.this, FormularioActivity.class));
        });

        configurarCategoriasIniciales();
        configurarBuscador();
        findViewById(R.id.btnReintentar).setOnClickListener(v -> cargarRecetas());
        cargarCategorias();
        cargarRecetas();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (recargarAlVolver) {
            recargarAlVolver = false;
            cargarRecetas();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(buscarConDemora);
        super.onDestroy();
    }

    private void configurarCategoriasIniciales() {
        categoriasList.add(crearCategoriaDummy(0, getString(R.string.all_categorias)));
        categoriasList.add(crearCategoriaDummy(1, getString(R.string.platos_tipicos)));
        categoriasList.add(crearCategoriaDummy(2, "Sopas"));
        categoriasList.add(crearCategoriaDummy(3, "Bebidas"));
        categoriasList.add(crearCategoriaDummy(4, "Postres"));

        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categoriasList);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategorias.setAdapter(spinnerAdapter);
        spinnerCategorias.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (actualizandoCategorias || position < 0 || position >= categoriasList.size()) return;
                Integer nuevaCategoriaId = position == 0 ? null : categoriasList.get(position).getId();
                boolean cambio = nuevaCategoriaId == null
                        ? selectedCategoriaId != null
                        : !nuevaCategoriaId.equals(selectedCategoriaId);
                if (cambio) {
                    selectedCategoriaId = nuevaCategoriaId;
                    handler.removeCallbacks(buscarConDemora);
                    cargarRecetas();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void configurarBuscador() {
        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String busqueda = s.toString().trim();
                currentSearch = busqueda.isEmpty() ? null : busqueda;
                handler.removeCallbacks(buscarConDemora);
                handler.postDelayed(buscarConDemora, DEMORA_BUSQUEDA_MS);
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
    }

    private void cargarDatos() {
        cargarRecetas();
    }

    private void cargarCategorias() {
        repository.obtenerCategorias(new RecetaRepository.RepositoryCallback<List<CategoriaDto>>() {
            @Override
            public void onSuccess(List<CategoriaDto> result) {
                if (result == null || result.isEmpty()) return;

                Integer categoriaAnterior = selectedCategoriaId;
                actualizandoCategorias = true;
                categoriasList.clear();
                categoriasList.add(crearCategoriaDummy(0, getString(R.string.all_categorias)));
                categoriasList.addAll(result);
                spinnerAdapter.notifyDataSetChanged();

                int posicion = encontrarPosicionCategoria(categoriaAnterior);
                spinnerCategorias.setSelection(posicion);
                selectedCategoriaId = posicion == 0 ? null : categoriasList.get(posicion).getId();
                actualizandoCategorias = false;
            }

            @Override
            public void onError(String message) {
                // Se conservan las categor\u00edas de respaldo si la API no responde.
            }
        });
    }

    private int encontrarPosicionCategoria(Integer categoriaId) {
        if (categoriaId != null) {
            for (int i = 1; i < categoriasList.size(); i++) {
                if (categoriasList.get(i).getId() == categoriaId) return i;
            }
        }
        return 0;
    }

    private CategoriaDto crearCategoriaDummy(int id, String nombre) {
        CategoriaDto categoria = new CategoriaDto();
        categoria.setId(id);
        categoria.setNombre(nombre);
        return categoria;
    }

    private void cargarRecetas() {
        mostrarCarga();
        repository.obtenerRecetas(currentSearch, selectedCategoriaId, 1, 50,
                new RecetaRepository.RepositoryCallback<ResultadoPaginado<RecetaListaDto>>() {
                    @Override
                    public void onSuccess(ResultadoPaginado<RecetaListaDto> result) {
                        ocultarCarga();
                        List<RecetaListaDto> recetas = result == null ? null : result.getElementos();
                        if (recetas == null || recetas.isEmpty()) {
                            adapter.setRecetas(Collections.emptyList());
                            recyclerViewRecetas.setVisibility(View.GONE);
                            tvEmpty.setText(R.string.empty_recetas);
                            tvEmpty.setVisibility(View.VISIBLE);
                        } else {
                            tvEmpty.setVisibility(View.GONE);
                            errorContainer.setVisibility(View.GONE);
                            recyclerViewRecetas.setVisibility(View.VISIBLE);
                            adapter.setRecetas(recetas);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        ocultarCarga();
                        adapter.setRecetas(Collections.emptyList());
                        recyclerViewRecetas.setVisibility(View.GONE);
                        tvEmpty.setVisibility(View.GONE);
                        tvError.setText(message == null || message.trim().isEmpty()
                                ? getString(R.string.error_conexion) : message);
                        errorContainer.setVisibility(View.VISIBLE);
                        Toast.makeText(MainActivity.this, tvError.getText(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void mostrarCarga() {
        errorContainer.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);
    }

    private void ocultarCarga() {
        progressBar.setVisibility(View.GONE);
        swipeRefresh.setRefreshing(false);
    }
}