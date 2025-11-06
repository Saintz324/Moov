package com.example.moov_grupo4.ui.history;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.example.moov_grupo4.R;
import com.example.moov_grupo4.ui.workout.WorkoutDetailsActivity;

public class WorkoutAdapter extends RecyclerView.Adapter<WorkoutAdapter.ViewHolder> {
    private Context context;
    private Cursor cursor;

    public WorkoutAdapter(Context context, Cursor cursor) {
        this.context = context;
        this.cursor = cursor;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_workout, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        if (cursor.moveToPosition(position)) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
            String tipo = cursor.getString(cursor.getColumnIndexOrThrow("tipo_atividade"));
            double dist = cursor.getDouble(cursor.getColumnIndexOrThrow("distancia"));
            int dur = cursor.getInt(cursor.getColumnIndexOrThrow("duracao"));
            double cal = cursor.getDouble(cursor.getColumnIndexOrThrow("calorias"));

            holder.txtTipo.setText(tipo);
            holder.txtDistancia.setText(String.format("%.2f km", dist));
            holder.txtDuracao.setText(formatSeg(dur));
            holder.txtCalorias.setText(String.format("%.0f kcal", cal));

            // 🔹 Clique para abrir detalhes
            holder.itemView.setOnClickListener(v -> {
                Intent i = new Intent(context, WorkoutDetailsActivity.class);
                i.putExtra("workout_id", id);
                context.startActivity(i);
            });
        }
    }

    @Override
    public int getItemCount() {
        return cursor.getCount();
    }

    private String formatSeg(int s) {
        int h = s / 3600, m = (s % 3600) / 60, se = s % 60;
        return String.format("%02d:%02d:%02d", h, m, se);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtTipo, txtDistancia, txtDuracao, txtCalorias;

        public ViewHolder(View itemView) {
            super(itemView);
            txtTipo = itemView.findViewById(R.id.txtTipo);
            txtDistancia = itemView.findViewById(R.id.txtDistancia);
            txtDuracao = itemView.findViewById(R.id.txtDuracao);
            txtCalorias = itemView.findViewById(R.id.txtCalorias);
        }
    }
}
