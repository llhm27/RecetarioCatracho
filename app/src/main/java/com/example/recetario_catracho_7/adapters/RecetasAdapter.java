package com.example.recetario_catracho_7.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import com.example.recetario_catracho_7.R;
import com.example.recetario_catracho_7.models.Dificultad;
import com.example.recetario_catracho_7.models.RecetaListaDto;
import com.example.recetario_catracho_7.repository.RecetaRepository;
import java.util.ArrayList;
import java.util.List;

public class RecetasAdapter extends RecyclerView.Adapter<RecetasAdapter.RecetaViewHolder> {
    private List<RecetaListaDto> recetas = new ArrayList<>();
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(RecetaListaDto receta);
    }

    public RecetasAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setRecetas(List<RecetaListaDto> recetas) {
        this.recetas = recetas != null ? recetas : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RecetaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_receta, parent, false);
        return new RecetaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecetaViewHolder holder, int position) {
        RecetaListaDto receta = recetas.get(position);
        holder.tvNombre.setText(receta.getNombre());
        holder.tvCategoria.setText(receta.getCategoriaNombre());
        
        Dificultad dif = Dificultad.fromValue(receta.getDificultad());
        holder.tvDificultad.setText("Dificultad: " + dif.getDisplayName());
        
        holder.tvTiempo.setText("Tiempo: " + receta.getTiempoPreparacionMin() + " min");
        holder.tvPorciones.setText("Porciones: " + receta.getPorciones());

        // Si la receta no tiene foto, la API responde 404 y queda el ícono por defecto.
        Glide.with(holder.ivImagen)
                .load(RecetaRepository.urlImagen(receta.getId()))
                .signature(new ObjectKey(RecetaRepository.getVersionImagenes()))
                .placeholder(R.drawable.ic_receta_sin_imagen)
                .error(R.drawable.ic_receta_sin_imagen)
                .centerCrop()
                .into(holder.ivImagen);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(receta);
        });
    }

    @Override
    public int getItemCount() {
        return recetas.size();
    }

    static class RecetaViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvCategoria, tvDificultad, tvTiempo, tvPorciones;
        ImageView ivImagen;

        public RecetaViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombre);
            tvCategoria = itemView.findViewById(R.id.tvCategoria);
            tvDificultad = itemView.findViewById(R.id.tvDificultad);
            tvTiempo = itemView.findViewById(R.id.tvTiempo);
            tvPorciones = itemView.findViewById(R.id.tvPorciones);
            ivImagen = itemView.findViewById(R.id.ivImagen);
        }
    }
}
