package com.aqarcom.app.ui.admin;

import android.app.Activity;
import android.view.View;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.User;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.ui.common.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class OwnerPicker {
    private OwnerPicker() {}

    public interface Picked { void onPicked(String ownerId); }

    public static void pick(Activity a, View anchor, String role, Picked cb) {
        Map<String, String> q = new HashMap<>();
        q.put("role", role);
        q.put("status", "active");
        q.put("limit", "100");
        ApiClient.admin().users(q).enqueue(new ApiCallback<List<User>>() {
            @Override public void onSuccess(List<User> users, PageMeta meta) {
                String[] names = new String[users.size() + 1];
                names[0] = a.getString(R.string.admin_as_me);
                for (int i = 0; i < users.size(); i++) {
                    User u = users.get(i);
                    names[i + 1] = u.fullName + (u.companyName != null && !u.companyName.isEmpty() ? " · " + u.companyName : "") + "\n" + u.email;
                }
                new MaterialAlertDialogBuilder(a)
                        .setTitle(R.string.admin_pick_owner)
                        .setItems(names, (d, which) -> cb.onPicked(which == 0 ? null : users.get(which - 1).id))
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }

            @Override public void onError(ApiError e) { Ui.error(anchor, e); }
        });
    }
}
