package com.aqarcom.app.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.databinding.ActivityAdminListBinding;
import com.aqarcom.app.databinding.ItemAdminRowBinding;
import com.aqarcom.app.databinding.ItemFilterChipBinding;
import com.aqarcom.app.ui.base.BaseActivity;
import com.aqarcom.app.ui.common.EndlessScroll;
import com.aqarcom.app.ui.common.StateView;
import com.aqarcom.app.ui.common.Ui;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

public abstract class AdminListActivity<T> extends BaseActivity {
    protected static final int PAGE_SIZE = 20;

    protected ActivityAdminListBinding b;
    protected StateView state;
    protected final List<T> items = new ArrayList<>();
    protected String filter;
    protected String query = "";
    private int page = 1;
    private EndlessScroll scroll;
    private RecyclerView.Adapter<VH> adapter;
    private Call<ApiResponse<List<T>>> inFlight;

    protected abstract String screenTitle();

    protected abstract Call<ApiResponse<List<T>>> request(Map<String, String> params);

    protected abstract void bind(ItemAdminRowBinding v, T item);

    protected abstract void onItemClick(T item);

    protected void onItemMore(T item) { onItemClick(item); }

    protected Map<String, String> filters() { return null; }

    protected void addParams(Map<String, String> params) { }

    protected String filterParam() { return "status"; }

    protected boolean searchable() { return true; }

    protected String addLabel() { return null; }

    protected void onAdd() { }

    protected int emptyIcon() { return R.drawable.ic_list; }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityAdminListBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        setupToolbar(b.toolbar, screenTitle(), true);
        state = new StateView(b.state);

        b.tilSearch.setVisibility(searchable() ? View.VISIBLE : View.GONE);
        b.etSearch.setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                Ui.hideKeyboard(this);
                query = Ui.text(b.etSearch);
                reload();
                return true;
            }
            return false;
        });
        b.tilSearch.setEndIconOnClickListener(v -> {
            b.etSearch.setText("");
            query = "";
            reload();
        });

        Map<String, String> f = filters();
        if (f == null || f.isEmpty()) b.scrollChips.setVisibility(View.GONE);
        else {
            boolean first = true;
            for (Map.Entry<String, String> e : f.entrySet()) {
                Chip c = ItemFilterChipBinding.inflate(getLayoutInflater(), b.chips, false).getRoot();
                c.setText(e.getValue());
                c.setId(View.generateViewId());
                c.setTag(e.getKey());
                b.chips.addView(c);
                if (first) {
                    c.setChecked(true);
                    filter = e.getKey().isEmpty() ? null : e.getKey();
                    first = false;
                }
            }
            b.chips.setOnCheckedStateChangeListener((g, ids) -> {
                if (ids.isEmpty()) return;
                String key = (String) g.findViewById(ids.get(0)).getTag();
                filter = key == null || key.isEmpty() ? null : key;
                reload();
            });
        }

        if (addLabel() != null) {
            b.fabAdd.setText(addLabel());
            b.fabAdd.setVisibility(View.VISIBLE);
            b.fabAdd.setOnClickListener(v -> onAdd());
        }

        adapter = new RecyclerView.Adapter<VH>() {
            @NonNull
            @Override
            public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
                return new VH(ItemAdminRowBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
            }

            @Override
            public void onBindViewHolder(@NonNull VH h, int pos) {
                T item = items.get(pos);
                h.b.tvStatus.setVisibility(View.GONE);
                h.b.tvBadge.setVisibility(View.GONE);
                h.b.tvMeta.setVisibility(View.VISIBLE);
                h.b.btnMore.setVisibility(View.VISIBLE);
                bind(h.b, item);
                h.b.getRoot().setOnClickListener(x -> onItemClick(item));
                h.b.btnMore.setOnClickListener(x -> onItemMore(item));
            }

            @Override public int getItemCount() { return items.size(); }
        };
        LinearLayoutManager lm = new LinearLayoutManager(this);
        b.list.setLayoutManager(lm);
        b.list.setAdapter(adapter);
        scroll = new EndlessScroll() {
            @Override public void loadMore() { load(page + 1); }
        };
        b.list.addOnScrollListener(scroll);
        b.swipe.setColorSchemeResources(R.color.aq_blue, R.color.aq_gold);
        b.swipe.setOnRefreshListener(this::reload);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    protected void reload() {
        scroll.reset();
        load(1);
    }

    private void load(int p) {
        if (inFlight != null) inFlight.cancel();
        if (p == 1 && items.isEmpty()) state.loading();
        Map<String, String> params = new HashMap<>();
        params.put("page", String.valueOf(p));
        params.put("limit", String.valueOf(PAGE_SIZE));
        if (filter != null && filterParam() != null) params.put(filterParam(), filter);
        if (searchable() && !query.isEmpty()) params.put("q", query);
        addParams(params);
        inFlight = request(params);
        inFlight.enqueue(new ApiCallback<List<T>>() {
            @Override public void onSuccess(List<T> list, PageMeta meta) {
                b.swipe.setRefreshing(false);
                page = p;
                if (p == 1) items.clear();
                if (list != null) items.addAll(list);
                adapter.notifyDataSetChanged();
                boolean more = meta != null ? p < meta.totalPages : list != null && list.size() >= PAGE_SIZE;
                scroll.setHasMore(more);
                scroll.setLoading(false);
                b.tvCount.setText(meta != null ? "العدد: " + meta.total : "");
                if (items.isEmpty()) state.empty(emptyIcon(), "لا توجد عناصر", null);
                else state.hide();
            }

            @Override public void onError(ApiError e) {
                b.swipe.setRefreshing(false);
                scroll.setLoading(false);
                if (items.isEmpty()) state.error(e, AdminListActivity.this::reload);
                else Ui.error(b.getRoot(), e);
            }
        });
    }

    protected void done(String message) {
        Ui.snack(b.getRoot(), message);
        reload();
    }

    protected <R> ApiCallback<R> after(String message) {
        return new ApiCallback<R>() {
            @Override public void onSuccess(R data, PageMeta meta) { done(message); }
            @Override public void onError(ApiError e) { Ui.error(b.getRoot(), e); }
        };
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemAdminRowBinding b;
        VH(ItemAdminRowBinding b) { super(b.getRoot()); this.b = b; }
    }
}
