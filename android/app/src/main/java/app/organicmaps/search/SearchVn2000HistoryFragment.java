package app.organicmaps.search;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import app.organicmaps.R;
import app.organicmaps.util.UiUtils;
import app.organicmaps.widget.PlaceholderView;
import java.util.ArrayList;
import java.util.List;

/** History tab of the search sheet: the VN2000 points entered before. A tap shows the point on the map. */
public class SearchVn2000HistoryFragment extends Fragment
{
  private static final int TYPE_ITEM = 0;
  private static final int TYPE_CLEAR = 1;

  private final List<Vn2000History.Entry> mEntries = new ArrayList<>();
  private Adapter mAdapter;
  private PlaceholderView mPlaceholder;

  @Nullable
  @Override
  public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState)
  {
    return inflater.inflate(R.layout.fragment_search_base, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState)
  {
    super.onViewCreated(view, savedInstanceState);
    final RecyclerView recycler = view.findViewById(R.id.recycler);
    recycler.setLayoutManager(new LinearLayoutManager(view.getContext()));
    mAdapter = new Adapter();
    recycler.setAdapter(mAdapter);
    mPlaceholder = view.findViewById(R.id.placeholder);
    mPlaceholder.setContent(R.string.vn2000_history_empty_title, R.string.vn2000_history_empty_text);

    final SearchFragment parent = (SearchFragment) requireParentFragment();
    parent.setRecyclerScrollListener(recycler);

    new ViewModelProvider(requireActivity())
        .get(SearchPageViewModel.class)
        .getHistoryRefreshRequest()
        .observe(getViewLifecycleOwner(), ignored -> reload());
  }

  private void reload()
  {
    mEntries.clear();
    mEntries.addAll(Vn2000History.load(requireContext()));
    mAdapter.notifyDataSetChanged();
    UiUtils.showIf(mEntries.isEmpty(), mPlaceholder);
  }

  private void show(@NonNull Vn2000History.Entry entry)
  {
    ((SearchFragment) requireParentFragment()).showVn2000OnMap(entry);
  }

  private class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>
  {
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType)
    {
      final LayoutInflater inflater = LayoutInflater.from(parent.getContext());
      if (viewType == TYPE_CLEAR)
      {
        final View v = inflater.inflate(R.layout.item_search_clear_history, parent, false);
        v.setOnClickListener(x -> {
          Vn2000History.clear(requireContext());
          reload();
        });
        return new RecyclerView.ViewHolder(v) {};
      }
      return new ItemHolder(inflater.inflate(R.layout.item_vn2000_history, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position)
    {
      if (holder instanceof ItemHolder)
        ((ItemHolder) holder).bind(mEntries.get(position));
    }

    @Override
    public int getItemCount()
    {
      return mEntries.isEmpty() ? 0 : mEntries.size() + 1;
    }

    @Override
    public int getItemViewType(int position)
    {
      return position < mEntries.size() ? TYPE_ITEM : TYPE_CLEAR;
    }
  }

  private class ItemHolder extends RecyclerView.ViewHolder
  {
    private final TextView mTitle;
    private final TextView mSubtitle;
    private Vn2000History.Entry mEntry;

    ItemHolder(@NonNull View itemView)
    {
      super(itemView);
      mTitle = itemView.findViewById(R.id.title);
      mSubtitle = itemView.findViewById(R.id.subtitle);
      itemView.setOnClickListener(v -> show(mEntry));
      ((ImageView) itemView.findViewById(R.id.delete)).setOnClickListener(v -> {
        Vn2000History.remove(requireContext(), mEntry);
        reload();
      });
    }

    void bind(@NonNull Vn2000History.Entry entry)
    {
      mEntry = entry;
      final String coords = entry.province + "  X " + entry.x + "  Y " + entry.y;
      mTitle.setText(entry.name.isEmpty() ? coords : entry.name);
      mSubtitle.setText(coords);
      UiUtils.showIf(!entry.name.isEmpty(), mSubtitle);
    }
  }
}
