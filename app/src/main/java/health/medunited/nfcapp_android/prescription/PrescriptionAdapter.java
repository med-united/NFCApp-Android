package health.medunited.nfcapp_android.prescription;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import health.medunited.nfcapp_android.R;

public class PrescriptionAdapter extends RecyclerView.Adapter<PrescriptionAdapter.PrescriptionViewHolder> {

    private final List<Prescription> prescriptions;

    public PrescriptionAdapter(List<Prescription> prescriptions) {
        this.prescriptions = prescriptions;
    }

    @NonNull
    @Override
    public PrescriptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_prescription_card, parent, false);
        return new PrescriptionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PrescriptionViewHolder holder, int position) {
        Prescription prescription = prescriptions.get(position);
        holder.prescriptionIdTextView.setText(prescription.getPrescriptionId());
        holder.accessCodeTextView.setText(prescription.getAccessCode());
    }

    @Override
    public int getItemCount() {
        return prescriptions.size();
    }

    static class PrescriptionViewHolder extends RecyclerView.ViewHolder {
        TextView prescriptionIdTextView;
        TextView accessCodeTextView;

        PrescriptionViewHolder(@NonNull View itemView) {
            super(itemView);
            prescriptionIdTextView = itemView.findViewById(R.id.prescriptionIdTextView);
            accessCodeTextView = itemView.findViewById(R.id.accessCodeTextView);
            // Bind more views as needed
        }
    }
}
