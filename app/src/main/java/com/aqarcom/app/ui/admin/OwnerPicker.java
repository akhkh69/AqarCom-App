package com.aqarcom.app.ui.admin;

import android.app.Activity;
import android.view.View;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.User;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.ui.common.Labels;
import com.aqarcom.app.ui.common.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class OwnerPicker {
    private static final String[] ROLES = {"property_owner", "project_owner"};

    private OwnerPicker() {}

    public interface Picked { void onPicked(String ownerId); }

    public static void pick(Activity a, View anchor, Picked cb) {
        fetch(a, anchor, 0, new ArrayList<>(), cb);
    }

    private static void fetch(Activity a, View anchor, int index, List<User> acc, Picked cb) {
        if (index >= ROLES.length) {
            show(a, acc, cb);
            return;
        }
        Map<String, String> q = new HashMap<>();
        q.put("role", ROLES[index]);
        q.put("status", "active");
        q.put("limit", "100");
        ApiClient.admin().users(q).enqueue(new ApiCallback<List<User>>() {
            @Override public void onSuccess(List<User> users, PageMeta meta) {
                if (users != null) acc.addAll(users);
                fetch(a, anchor, index + 1, acc, cb);
            }

            @Override public void onError(ApiError e) { Ui.error(anchor, e); }
        });
    }

    private static void show(Activity a, List<User> users, Picked cb) {
        String[] names = new String[users.size() + 1];
        names[0] = a.getString(R.string.admin_as_me);
        for (int i = 0; i < users.size(); i++) {
            User u = users.get(i);
            names[i + 1] = u.fullName + (u.companyName != null && !u.companyName.isEmpty() ? " · " + u.companyName : "")
                    + "\n" + Labels.of(Labels.ROLES, u.role) + " · " + u.email;
        }
        new MaterialAlertDialogBuilder(a)
                .setTitle(R.string.admin_pick_owner)
                .setItems(names, (d, which) -> cb.onPicked(which == 0 ? null : users.get(which - 1).id))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
