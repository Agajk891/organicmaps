package app.organicmaps.search;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import app.organicmaps.MwmApplication;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Points entered in the VN2000 tab, newest first. Kept per device in preferences. */
final class Vn2000History
{
  static final class Entry
  {
    @NonNull
    final String name;
    @NonNull
    final String province;
    @NonNull
    final String x;
    @NonNull
    final String y;

    Entry(@NonNull String name, @NonNull String province, @NonNull String x, @NonNull String y)
    {
      this.name = name;
      this.province = province;
      this.x = x;
      this.y = y;
    }

    @NonNull
    String toQuery()
    {
      return String.format(Locale.US, "VN2000 %s %s %s", province, x, y);
    }

    /** Title of the pin's place page: the point name, or the province when there is none. */
    @NonNull
    String pinTitle()
    {
      return name.isEmpty() ? province : name;
    }

    @NonNull
    String pinSubtitle()
    {
      final String coords = "X " + x + "  Y " + y;
      return name.isEmpty() ? coords : province + " · " + coords;
    }

    boolean samePoint(@NonNull Entry other)
    {
      return province.equals(other.province) && x.equals(other.x) && y.equals(other.y);
    }
  }

  private static final String KEY = "Vn2000History";
  private static final int MAX_ENTRIES = 100;

  private Vn2000History() {}

  @NonNull
  static List<Entry> load(@NonNull Context context)
  {
    final List<Entry> res = new ArrayList<>();
    try
    {
      final JSONArray array = new JSONArray(prefs(context).getString(KEY, "[]"));
      for (int i = 0; i < array.length(); i++)
      {
        final JSONObject o = array.optJSONObject(i);
        if (o == null || !o.has("province") || !o.has("x") || !o.has("y"))
          continue;
        res.add(new Entry(o.optString("name"), o.optString("province"), o.optString("x"), o.optString("y")));
      }
    }
    catch (JSONException ignored)
    {
      // An unreadable value only loses the history.
    }
    return res;
  }

  /** Puts the point on top; a repeated point replaces its older entry and keeps its name if none is given. */
  static void add(@NonNull Context context, @NonNull Entry entry)
  {
    final List<Entry> list = load(context);
    Entry toAdd = entry;
    for (int i = 0; i < list.size(); i++)
    {
      if (list.get(i).samePoint(entry))
      {
        if (entry.name.isEmpty())
          toAdd = list.get(i);
        list.remove(i);
        break;
      }
    }
    list.add(0, toAdd);
    save(context, list.size() > MAX_ENTRIES ? list.subList(0, MAX_ENTRIES) : list);
  }

  static void remove(@NonNull Context context, @NonNull Entry entry)
  {
    final List<Entry> list = load(context);
    for (int i = 0; i < list.size(); i++)
    {
      if (list.get(i).samePoint(entry))
      {
        list.remove(i);
        break;
      }
    }
    save(context, list);
  }

  static void clear(@NonNull Context context)
  {
    save(context, new ArrayList<>());
  }

  private static void save(@NonNull Context context, @NonNull List<Entry> list)
  {
    final JSONArray array = new JSONArray();
    try
    {
      for (Entry e : list)
      {
        array.put(new JSONObject()
                      .put("name", e.name)
                      .put("province", e.province)
                      .put("x", e.x)
                      .put("y", e.y));
      }
    }
    catch (JSONException e)
    {
      return;
    }
    prefs(context).edit().putString(KEY, array.toString()).apply();
  }

  @NonNull
  private static SharedPreferences prefs(@NonNull Context context)
  {
    return MwmApplication.prefs(context);
  }
}
