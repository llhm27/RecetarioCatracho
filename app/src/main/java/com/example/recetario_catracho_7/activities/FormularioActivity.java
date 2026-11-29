package com.example.recetario_catracho_7.activities;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.recetario_catracho_7.R;
import com.example.recetario_catracho_7.models.CategoriaDto;
import com.example.recetario_catracho_7.models.CrearRecetaDto;
import com.example.recetario_catracho_7.models.Dificultad;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.repository.RecetaRepository;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class FormularioActivity extends AppCompatActivity {
    private TextView tvFormTitle;
    private TextInputEditText etNombre, etTiempo, etPorciones, etIngredientes, etPasos;
    private Spinner spinnerFormCategoria, spinnerFormDificultad;
    private Button btnGuardar;
    private RecetaRepository repository;
    private int recetaId = -1;
    private List<CategoriaDto> categoriasList = new ArrayList<>();
    private RecetaDto recetaEditando;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario);

        repository = new RecetaRepository();
        tvFormTitle = findViewById(R.id.tvFormTitle);
        etNombre = findViewById(R.id.etNombre);
        etTiempo = findViewById(R.id.etTiempo);
        etPorciones = findViewById(R.id.etPorciones);
        etIngredientes = findViewById(R.id.etIngredientes);
        etPasos = findViewById(R.id.etPasos);
        spinnerFormCategoria = findViewById(R.id.spinnerFormCategoria);
        spinnerFormDificultad = findViewById(R.id.spinnerFormDificultad);
        btnGuardar = findViewById(R.id.btnGuardar);

        String[] dificultades = new String[Dificultad.values().length];
        for (int i = 0; i < Dificultad.values().length; i++) {
            dificultades[i] = Dificultad.values()[i].getDisplayName();
        }
        ArrayAdapter<String> difAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, dificultades);
        difAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFormDificultad.setAdapter(difAdapter);

        categoriasList.add(crearCategoriaDummy(1, "Platos T\u00edpicos"));
        categoriasList.add(crearCategoriaDummy(2, "Sopas"));
        categoriasList.add(crearCategoriaDummy(3, "Bebidas"));
        categoriasList.add(crearCategoriaDummy(4, "Postres"));
        configurarSpinnerFormCategoria();

        recetaId = getIntent().getIntExtra("RECETA_ID", -1);
        if (recetaId != -1) {
            tvFormTitle.setText("Editar Receta");
            cargarRecetaExistente();
        }
        cargarCategorias();
        btnGuardar.setOnClickListener(v -> validarYGuardar());
    }

    private void cargarCategorias() {
        repository.obtenerCategorias(new RecetaRepository.RepositoryCallback<List<CategoriaDto>>() {
            @Override
            public void onSuccess(List<CategoriaDto> result) {
                if (result != null && !result.isEmpty()) {
                    categoriasList = result;
                    configurarSpinnerFormCategoria();
                }
            }

            @Override
            public void onError(String message) {
                // Se conservan las categor\u00edas de respaldo si la API no responde.
            }
        });
    }

    private CategoriaDto crearCategoriaDummy(int id, String nombre) {
        CategoriaDto categoria = new CategoriaDto();
        categoria.setId(id);
        categoria.setNombre(nombre);
        return categoria;
    }

    private void configurarSpinnerFormCategoria() {
        ArrayAdapter<CategoriaDto> catAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categoriasList);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFormCategoria.setAdapter(catAdapter);
        if (recetaEditando != null) seleccionarCategoriaActual(recetaEditando.getCategoriaId());
    }

    private void cargarRecetaExistente() {
        repository.obtenerRecetaPorId(recetaId, new RecetaRepository.RepositoryCallback<RecetaDto>() {
            @Override
            public void onSuccess(RecetaDto result) {
                recetaEditando = result;
                etNombre.setText(result.getNombre());
                etTiempo.setText(String.valueOf(result.getTiempoPreparacionMin()));
                etPorciones.setText(String.valueOf(result.getPorciones()));
                etIngredientes.setText(result.getIngredientes());
                etPasos.setText(result.getPasos());
                seleccionarDificultad(result.getDificultad());
                seleccionarCategoriaActual(result.getCategoriaId());
            }

            @Override
            public void onError(String message) {
                Toast.makeText(FormularioActivity.this, message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void seleccionarCategoriaActual(int categoriaId) {
        for (int i = 0; i < categoriasList.size(); i++) {
            if (categoriasList.get(i).getId() == categoriaId) {
                spinnerFormCategoria.setSelection(i);
                return;
            }
        }
    }

    private void seleccionarDificultad(int valorApi) {
        Dificultad dificultad = Dificultad.fromValue(valorApi);
        spinnerFormDificultad.setSelection(dificultad.ordinal());
    }

    private void validarYGuardar() {
        if (!btnGuardar.isEnabled()) return;
        limpiarErrores();

        String nombre = texto(etNombre);
        String tiempoTexto = texto(etTiempo);
        String porcionesTexto = texto(etPorciones);
        String ingredientes = texto(etIngredientes);
        String pasos = texto(etPasos);
        boolean valido = true;

        if (nombre.isEmpty()) {
            etNombre.setError("El nombre es obligatorio.");
            valido = false;
        } else if (nombre.length() > 100) {
            etNombre.setError("El nombre no puede superar 100 caracteres.");
            valido = false;
        }

        Integer tiempo = leerEntero(etTiempo, tiempoTexto, "El tiempo es obligatorio.", 1, 600);
        Integer porciones = leerEntero(etPorciones, porcionesTexto,
                "Las porciones son obligatorias.", 1, 50);
        if (tiempo == null || porciones == null) valido = false;

        if (ingredientes.isEmpty()) {
            etIngredientes.setError("Los ingredientes son obligatorios.");
            valido = false;
        } else if (ingredientes.length() > 2000) {
            etIngredientes.setError("Los ingredientes no pueden superar 2000 caracteres.");
            valido = false;
        }

        if (pasos.isEmpty()) {
            etPasos.setError("Los pasos son obligatorios.");
            valido = false;
        } else if (pasos.length() > 4000) {
            etPasos.setError("Los pasos no pueden superar 4000 caracteres.");
            valido = false;
        }

        if (!valido) {
            enfocarPrimerError();
            return;
        }
        if (spinnerFormCategoria.getSelectedItem() == null) {
            Toast.makeText(this, "Seleccione una categor\u00eda.", Toast.LENGTH_SHORT).show();
            return;
        }

        CategoriaDto categoria = (CategoriaDto) spinnerFormCategoria.getSelectedItem();
        Dificultad dificultad = Dificultad.values()[spinnerFormDificultad.getSelectedItemPosition()];
        CrearRecetaDto dto = new CrearRecetaDto(nombre, categoria.getId(), dificultad.getValue(),
                tiempo, porciones, ingredientes, pasos);
        guardar(dto);
    }

    private Integer leerEntero(TextInputEditText campo, String valor, String mensajeObligatorio,
                               int minimo, int maximo) {
        if (valor.isEmpty()) {
            campo.setError(mensajeObligatorio);
            return null;
        }
        final int numero;
        try {
            numero = Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            campo.setError("Ingrese un n\u00famero v\u00e1lido.");
            return null;
        }
        if (numero < minimo || numero > maximo) {
            campo.setError("El valor debe estar entre " + minimo + " y " + maximo + ".");
            return null;
        }
        return numero;
    }

    private String texto(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }

    private void limpiarErrores() {
        etNombre.setError(null);
        etTiempo.setError(null);
        etPorciones.setError(null);
        etIngredientes.setError(null);
        etPasos.setError(null);
    }

    private void enfocarPrimerError() {
        if (etNombre.getError() != null) etNombre.requestFocus();
        else if (etTiempo.getError() != null) etTiempo.requestFocus();
        else if (etPorciones.getError() != null) etPorciones.requestFocus();
        else if (etIngredientes.getError() != null) etIngredientes.requestFocus();
        else if (etPasos.getError() != null) etPasos.requestFocus();
    }

    private void guardar(CrearRecetaDto dto) {
        btnGuardar.setEnabled(false);
        if (recetaId == -1) {
            repository.crearReceta(dto, new RecetaRepository.RepositoryCallback<RecetaDto>() {
                @Override
                public void onSuccess(RecetaDto result) {
                    Toast.makeText(FormularioActivity.this, "Receta creada exitosamente.", Toast.LENGTH_SHORT).show();
                    finish();
                }

                @Override
                public void onError(String message) {
                    btnGuardar.setEnabled(true);
                    Toast.makeText(FormularioActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            repository.actualizarReceta(recetaId, dto, new RecetaRepository.RepositoryCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Toast.makeText(FormularioActivity.this, "Receta actualizada exitosamente.", Toast.LENGTH_SHORT).show();
                    finish();
                }

                @Override
                public void onError(String message) {
                    btnGuardar.setEnabled(true);
                    Toast.makeText(FormularioActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        }
    }
}