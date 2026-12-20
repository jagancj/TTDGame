/*
 * This file is part of OpenTTD.
 * OpenTTD is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 2.
 * OpenTTD is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details. You should have received a copy of the GNU General Public License along with OpenTTD. If not, see <https://www.gnu.org/licenses/old-licenses/gpl-2.0>.
 */

/** @file android_jni.cpp JNI bridge for Android Compose HUD overlay. */

#include "../../stdafx.h"
#include "../../openttd.h"
#include "../../company_base.h"
#include "../../company_func.h"
#include "../../timer/timer_game_calendar.h"
#include "../../gfx_func.h"
#include "../../gui.h"
#include "../../fios.h"
#include "../../fileio_func.h"
#include "../../saveload/saveload.h"
#include "../../saveload/saveload_func.h"
#include "../../company_gui.h"
#include "../../rail_gui.h"
#include "../../rail_cmd.h"
#include "../../road_gui.h"
#include "../../road_cmd.h"
#include "../../landscape_cmd.h"
#include "../../tile_map.h"
#include "../../landscape.h"
#include "../../terraform_gui.h"
#include "../../smallmap_gui.h"
#include "../../vehicle_gui.h"
#include "../../vehicle_base.h"
#include "../../vehicle_func.h"
#include "../../vehicle_cmd.h"
#include "../../train_cmd.h"
#include "../../roadveh_cmd.h"
#include "../../depot_base.h"
#include "../../depot_map.h"
#include "../../engine_base.h"
#include "../../engine_func.h"
#include "../../engine_gui.h"
#include "../../order_base.h"
#include "../../order_cmd.h"
#include "../../bridge.h"
#include "../../tunnelbridge_map.h"
#include "../../tunnelbridge_cmd.h"
#include "../../station_gui.h"
#include "../../station_base.h"
#include "../../station_map.h"
#include "../../station_cmd.h"
#include "../../town.h"
#include "../../town_cmd.h"
#include "../../industry.h"
#include "../../industry_map.h"
#include "../../cargotype.h"
#include "../../widgets/rail_widget.h"
#include "../../widgets/road_widget.h"
#include "../../widgets/dock_widget.h"
#include "../../tile_map.h"
#include "../../table/strings.h"
#include "../../newgrf_config.h"
#include "../../strings_func.h"
#include "../../tilehighlight_func.h"
#include "../../viewport_func.h"
#include "../../window_func.h"
#include "../../window_gui.h"
#include "../../command_func.h"
#include "../../misc_cmd.h"
#include "../../genworld.h"
#include "../../core/random_func.hpp"
#include "../../core/backup_type.hpp"
#include "../../zoom_func.h"
#include "../../settings_type.h"
#include "../../network/network_content.h"
#include "../../network/network_content_gui.h"
#include "../../video/video_driver.hpp"
#include "../../blitter/factory.hpp"

#include <jni.h>
#include <android/log.h>
#include <algorithm>
#include <array>
#include <atomic>
#include <cctype>
#include <cmath>
#include <mutex>
#include <unordered_map>
#include <unordered_set>
#include <vector>

#include "../../safeguards.h"

extern RailType _last_built_railtype;
extern RoadType _last_built_roadtype;
extern RoadType _last_built_tramtype;

namespace {

enum AndroidHudAction : jint {
	ACTION_NEW_GAME = 1,
	ACTION_LOAD_GAME = 2,
	ACTION_GAME_OPTIONS = 3,
	ACTION_ONLINE_CONTENT = 4,
	ACTION_TOGGLE_PAUSE = 10,
	ACTION_TOGGLE_FAST_FORWARD = 11,
	ACTION_SAVE_GAME = 12,
	ACTION_OPEN_RAIL = 20,
	ACTION_OPEN_ROAD = 21,
	ACTION_OPEN_TRAM = 22,
	ACTION_OPEN_DOCK = 23,
	ACTION_OPEN_AIRPORT = 24,
	ACTION_OPEN_TERRAFORM = 25,
	ACTION_OPEN_TRAINS = 30,
	ACTION_OPEN_ROAD_VEHS = 31,
	ACTION_OPEN_SHIPS = 32,
	ACTION_OPEN_AIRCRAFT = 33,
	ACTION_OPEN_STATIONS = 34,
	ACTION_OPEN_FINANCES = 35,
	ACTION_OPEN_TOWNS = 36,
	ACTION_OPEN_INDUSTRIES = 37,
	ACTION_OPEN_MAP = 38,
	ACTION_ZOOM_IN = 40,
	ACTION_ZOOM_OUT = 41,
	ACTION_CANCEL_TOOL = 42,
	ACTION_CLOSE_TOP_WINDOW = 43,
};

bool HasOpenDialogWindow()
{
	for (const Window *w : Window::Iterate()) {
		switch (w->window_class) {
			case WindowClass::MainWindow:
			case WindowClass::MainToolbar:
			case WindowClass::Statusbar:
			case WindowClass::SelectGame:
			case WindowClass::ToolTips:
			case WindowClass::BuildToolbar:
			case WindowClass::ScenarioGenerateLandscape:
			case WindowClass::BuildSignal:
			case WindowClass::BuildStation:
			case WindowClass::BuildBusStation:
			case WindowClass::BuildTruckStation:
			case WindowClass::BuildWaypoint:
			case WindowClass::BuildDepot:
			case WindowClass::BuildTrees:
			case WindowClass::BuildBridge:
			case WindowClass::JoinStation:
			case WindowClass::LandInfo:
			case WindowClass::News:
			case WindowClass::ModalProgress:
			case WindowClass::SmallMap:
			case WindowClass::TownAuthority:
			case WindowClass::VehicleOrders:
			case WindowClass::VehicleDetails:
			case WindowClass::VehicleRefit:
			case WindowClass::TrainList:
			case WindowClass::RoadVehicleList:
			case WindowClass::ShipList:
			case WindowClass::AircraftList:
			case WindowClass::Finances:
			case WindowClass::TownDirectory:
			case WindowClass::IndustryDirectory:
			case WindowClass::StationList:
				continue;
			default:
				return true;
		}
	}
	return false;
}

std::mutex g_hud_mutex;
std::array<jlong, 53> g_hud_state{};

struct IndustryHighlightMarker {
	uint16_t id;
	uint tx;
	uint ty;
	uint8_t role; // 1 = Provider, 2 = Receiver
};

std::mutex g_ind_hl_mutex;
std::atomic<int> g_highlight_industry_id{-1};
std::unordered_set<uint16_t> g_highlight_providers;
std::unordered_set<uint16_t> g_highlight_receivers;
std::vector<IndustryHighlightMarker> g_highlight_markers;
std::string g_highlight_chain_label;

struct CachedEngineSprite {
	int width = 0;
	int height = 0;
	std::vector<jint> argb;
};

std::mutex g_sprite_cache_mutex;
int g_sprite_cache_company = -1;
std::unordered_map<uint16_t, CachedEngineSprite> g_sprite_cache;
bool g_confirm_active = false;
std::string g_confirm_caption;
std::string g_confirm_message;
std::function<void()> g_confirm_apply;
std::function<void()> g_confirm_cancel;

/* Modern Error Popup state */
bool g_error_active = false;
bool g_error_critical = false;
int g_error_x = 0;
int g_error_y = 0;
std::string g_error_summary;
std::string g_error_detailed;
std::string g_error_extra;

/* Modern Yes/No Query state */
bool g_query_active = false;
std::string g_query_caption;
std::string g_query_message;
WindowClass g_query_parent_class = WindowClass::MainWindow;
WindowNumber g_query_parent_number = 0;
void (*g_query_callback)(Window *, bool) = nullptr;

/* Modern Text Input Query state */
bool g_text_input_active = false;
std::string g_text_input_initial;
std::string g_text_input_caption;
uint g_text_input_maxsize = 64;
WindowClass g_text_input_parent_class = WindowClass::MainWindow;
WindowNumber g_text_input_parent_number = 0;

/* Modern Save/Load state: 0=none, 1=load, 2=save */
int g_saveload_mode = 0;
FileList g_saveload_files;

/* Modern Station/Town/Industry View IDs (-1 = none) */
int g_station_view_id = -1;
int g_town_view_id = -1;
int g_industry_view_id = -1;

/* Modern Depot, Vehicle View, Bridge Picker state */
int g_depot_tile = -1;
int g_depot_type = 0;
int g_vehicle_view_id = -1;
bool g_bridge_active = false;
int g_bridge_start = 0;
int g_bridge_end = 0;
int g_bridge_transport = 0;
int g_bridge_railtype = 0;
int g_bridge_roadtype = 0;
int g_land_info_tile = -1;

/* News banner state */
bool g_news_active = false;
std::string g_news_text;

/* Native SmallMap, HUD Sheet request, Order map pick state */
bool g_smallmap_open = false;
int g_hud_sheet_request = 0; // 1=Trains, 2=Road, 3=Ships, 4=Air, 5=Stations, 6=Finances, 7=Towns, 8=Industries
int g_vehicle_tab_request = 0; // 0=Overview, 1=Orders, 2=Refit, 3=Details
int g_order_pick_vehicle_id = -1;

/* Pan-by-default vs Draw-to-Preview state (default false = 1-finger pans safely until Draw is toggled) */
bool g_touch_paint_drag_mode = false;
bool g_preview_hold_drag_sizing = false;
int g_preview_mode = 0; // 0=none, 1=stamp, 2=lineA, 3=lineB
int g_preview_tile_a = -1;
int g_preview_tile_b = -1;
Point g_preview_world_pt{};
bool g_preview_can_rotate = false;
bool g_preview_is_two_point = false;
bool g_preview_valid = true;
int64_t g_preview_cost = -1;
std::string g_preview_label;
bool g_station_drag_user_chosen = false;

Window *FindRoadStationWindow()
{
	if (Window *w = FindWindowById(WindowClass::BuildBusStation, TransportType::Road); w != nullptr) return w;
	if (Window *w = FindWindowById(WindowClass::BuildTruckStation, TransportType::Road); w != nullptr) return w;
	return nullptr;
}

/* 1-Tap Undo stack */
struct UndoEntry {
	int type; // 0=rail_long, 1=rail_single, 2=road_long
	uint32_t start_tile;
	uint32_t end_tile;
	int track_or_dir;
	int roadtype;
	bool start_half;
	bool end_half;
};
std::vector<UndoEntry> g_undo_stack;

/* 8-Direction Cardinal Compass state */
int g_compass_pick_mode = 0; // 0=none, 1=pick A, 2=pick B
bool g_compass_active = false;
bool g_compass_swapped = false;
int g_compass_a_tile = -1;
int g_compass_b_tile = -1;
int g_compass_head_tile = -1;
int g_compass_target_tile = -1;
int g_compass_dir = 0; // 0=N, 1=NE, 2=E, 3=SE, 4=S, 5=SW, 6=W, 7=NW
std::string g_compass_a_label;
std::string g_compass_b_label;

std::string DescribeCompassTile(int tile_idx)
{
	if (tile_idx < 0 || !IsValidTile(static_cast<uint32_t>(tile_idx))) return "None";
	TileIndex t(static_cast<uint32_t>(tile_idx));
	if (IsTileType(t, TileType::Station)) {
		const BaseStation *st = BaseStation::GetByTile(t);
		if (st != nullptr) return st->GetCachedName();
	}
	if (IsTileType(t, TileType::Industry)) {
		const Industry *ind = Industry::GetByTile(t);
		if (ind != nullptr) return ind->GetCachedName();
	}
	const Town *town = ClosestTownFromTile(t, UINT_MAX);
	if (town != nullptr) {
		return fmt::format("{} ({},{})", town->GetCachedName(), TileX(t), TileY(t));
	}
	return fmt::format("Tile ({},{})", TileX(t), TileY(t));
}

int ComputeIsoCardinalDir(int head_idx, int target_idx)
{
	if (head_idx < 0 || target_idx < 0) return 0;
	TileIndex h(static_cast<uint32_t>(head_idx));
	TileIndex t(static_cast<uint32_t>(target_idx));
	if (!IsValidTile(h) || !IsValidTile(t)) return 0;
	int dx = static_cast<int>(TileX(t)) - static_cast<int>(TileX(h));
	int dy = static_cast<int>(TileY(t)) - static_cast<int>(TileY(h));
	double sx = 2.0 * static_cast<double>(dy - dx);
	double sy = static_cast<double>(dx + dy);
	if (sx == 0.0 && sy == 0.0) return 0;
	double deg = std::atan2(sx, -sy) * (180.0 / 3.14159265358979323846);
	if (deg < 0.0) deg += 360.0;
	return static_cast<int>((deg + 22.5) / 45.0) % 8;
}

void UpdateCompassProgress(uint32_t t1, uint32_t t2)
{
	if (!g_compass_active || g_compass_target_tile < 0) return;
	TileIndex target(static_cast<uint32_t>(g_compass_target_tile));
	TileIndex a(t1), b(t2);
	uint d1 = IsValidTile(a) ? DistanceManhattan(a, target) : UINT_MAX;
	uint d2 = IsValidTile(b) ? DistanceManhattan(b, target) : UINT_MAX;
	TileIndex best = (d2 < d1) ? b : a;
	g_compass_head_tile = static_cast<int>(best.base());
	g_compass_dir = ComputeIsoCardinalDir(g_compass_head_tile, g_compass_target_tile);
}

struct CachedContentItem {
	uint32_t id;
	uint8_t type;
	uint8_t state;
	uint32_t filesize;
	std::string name;
	std::string version;
	std::string description;
};
std::mutex g_content_mutex;
std::vector<CachedContentItem> g_content_cache;
bool g_content_downloading = false;

bool ContainsIgnoreCase(std::string_view haystack, std::string_view needle)
{
	if (needle.empty()) return true;
	auto it = std::search(haystack.begin(), haystack.end(), needle.begin(), needle.end(),
		[](unsigned char a, unsigned char b) { return std::tolower(a) == std::tolower(b); });
	return it != haystack.end();
}

} // namespace

void AndroidShowConstructionConfirm(std::string caption, std::string message, std::function<void()> on_apply, std::function<void()> on_cancel)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_confirm_caption = std::move(caption);
	g_confirm_message = std::move(message);
	g_confirm_apply = std::move(on_apply);
	g_confirm_cancel = std::move(on_cancel);
	g_confirm_active = true;
}

void AndroidShowErrorMessage(std::string summary, std::string detailed, std::string extra, bool is_critical, int x, int y)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_error_summary = std::move(summary);
	g_error_detailed = std::move(detailed);
	g_error_extra = std::move(extra);
	g_error_critical = is_critical;
	g_error_x = x;
	g_error_y = y;
	g_error_active = true;
}

bool AndroidHideErrorMessage()
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	bool was_active = g_error_active;
	g_error_active = false;
	return was_active;
}

void AndroidShowQuery(std::string caption, std::string message, WindowClass parent_class, WindowNumber parent_number, void (*callback)(Window *, bool))
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_query_caption = std::move(caption);
	g_query_message = std::move(message);
	g_query_parent_class = parent_class;
	g_query_parent_number = parent_number;
	g_query_callback = callback;
	g_query_active = true;
}

void AndroidShowQueryString(std::string initial, std::string caption, uint maxsize, WindowClass parent_class, WindowNumber parent_number)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_text_input_initial = std::move(initial);
	g_text_input_caption = std::move(caption);
	g_text_input_maxsize = maxsize;
	g_text_input_parent_class = parent_class;
	g_text_input_parent_number = parent_number;
	g_text_input_active = true;
}

void AndroidShowSaveLoad(bool is_save)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_saveload_mode = is_save ? 2 : 1;
}

void AndroidShowStationView(int station_id)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_station_view_id = station_id;
}

void AndroidShowTownView(int town_id)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_town_view_id = town_id;
}

int AndroidGetIndustryHighlightRole(uint16_t industry_id)
{
	if (g_highlight_industry_id.load(std::memory_order_relaxed) < 0) return 0;
	std::lock_guard<std::mutex> lock(g_ind_hl_mutex);
	if (g_highlight_providers.count(industry_id) != 0) return 1;
	if (g_highlight_receivers.count(industry_id) != 0) return 2;
	return 0;
}

static void RebuildIndustryHighlightOnMain(int ind_id)
{
	std::unordered_set<uint16_t> providers;
	std::unordered_set<uint16_t> receivers;
	std::vector<IndustryHighlightMarker> markers;
	std::string label;
	int active_id = -1;

	if (ind_id >= 0 && Industry::IsValidID(static_cast<IndustryID>(ind_id))) {
		const Industry *sel = Industry::Get(static_cast<IndustryID>(ind_id));
		active_id = ind_id;

		std::vector<CargoType> prod_cargos;
		for (const auto &p : sel->produced) {
			if (IsValidCargoType(p.cargo)) prod_cargos.push_back(p.cargo);
		}
		std::vector<CargoType> acc_cargos;
		for (const auto &a : sel->accepted) {
			if (IsValidCargoType(a.cargo)) acc_cargos.push_back(a.cargo);
		}

		std::vector<const Industry *> downstream;
		std::vector<const Industry *> upstream;
		for (const Industry *other : Industry::Iterate()) {
			if (other->index == sel->index) continue;
			bool takes_from_sel = false;
			for (CargoType c : prod_cargos) {
				if (other->IsCargoAccepted(c)) { takes_from_sel = true; break; }
			}
			if (takes_from_sel) downstream.push_back(other);

			bool feeds_sel = false;
			for (CargoType c : acc_cargos) {
				if (other->IsCargoProduced(c)) { feeds_sel = true; break; }
			}
			if (feeds_sel) upstream.push_back(other);
		}

		auto add_marker = [&markers](const Industry *ind, uint8_t role) {
			uint tx = TileX(ind->location.tile) + ind->location.w / 2;
			uint ty = TileY(ind->location.tile) + ind->location.h / 2;
			if (tx >= Map::SizeX()) tx = TileX(ind->location.tile);
			if (ty >= Map::SizeY()) ty = TileY(ind->location.tile);
			markers.push_back({ ind->index.base(), tx, ty, role });
		};

		if (!prod_cargos.empty() && !downstream.empty()) {
			/* Selected is Provider -> highlight downstream Receivers */
			providers.insert(sel->index.base());
			add_marker(sel, 1);
			for (const Industry *r : downstream) {
				receivers.insert(r->index.base());
				add_marker(r, 2);
			}
			std::string cname = GetString(CargoSpec::Get(prod_cargos[0])->name);
			label = fmt::format("{}: {} (Provider) -> {} Receiver{}", cname, sel->GetCachedName(), downstream.size(), downstream.size() == 1 ? "" : "s");
		} else if (!acc_cargos.empty() && !upstream.empty()) {
			/* Selected is Receiver -> highlight upstream Providers */
			receivers.insert(sel->index.base());
			add_marker(sel, 2);
			for (const Industry *p : upstream) {
				providers.insert(p->index.base());
				add_marker(p, 1);
			}
			std::string cname = GetString(CargoSpec::Get(acc_cargos[0])->name);
			label = fmt::format("{}: {} Supplier{} -> {} (Receiver)", cname, upstream.size(), upstream.size() == 1 ? "" : "s", sel->GetCachedName());
		} else if (!prod_cargos.empty()) {
			providers.insert(sel->index.base());
			add_marker(sel, 1);
			std::string cname = GetString(CargoSpec::Get(prod_cargos[0])->name);
			label = fmt::format("{}: {} (Provider -> Towns)", cname, sel->GetCachedName());
		} else {
			receivers.insert(sel->index.base());
			add_marker(sel, 2);
			label = fmt::format("{} (Receiver)", sel->GetCachedName());
		}
	}

	{
		std::lock_guard<std::mutex> lock(g_ind_hl_mutex);
		g_highlight_providers = std::move(providers);
		g_highlight_receivers = std::move(receivers);
		g_highlight_markers = std::move(markers);
		g_highlight_chain_label = std::move(label);
		g_highlight_industry_id.store(active_id, std::memory_order_release);
	}
	MarkWholeScreenDirty();
}

static void RenderEngineSpriteOnMain(EngineID eid)
{
	if (!Engine::IsValidID(eid)) return;
	Blitter *blitter = BlitterFactory::GetCurrentBlitter();
	if (blitter == nullptr || blitter->GetScreenDepth() != 32) return;

	int comp = static_cast<int>(_local_company.base());
	{
		std::lock_guard<std::mutex> lock(g_sprite_cache_mutex);
		if (g_sprite_cache_company != comp) {
			g_sprite_cache.clear();
			g_sprite_cache_company = comp;
		}
		if (g_sprite_cache.count(eid.base()) != 0) return;
	}

	const uint32_t sentinel = 0x00131922u;
	int w = Clamp(ScaleSpriteTrad(136), 96, 420);
	int h = Clamp(ScaleSpriteTrad(46), 36, 160);
	std::vector<uint32_t> buf(static_cast<size_t>(w * h), sentinel);

	DrawPixelInfo off{};
	off.dst_ptr = buf.data();
	off.left = 0;
	off.top = 0;
	off.width = w;
	off.height = h;
	off.pitch = w;
	off.zoom = ZoomLevel::Min;

	Backup<bool> disable_anim(_screen_disable_anim, true);
	Backup<DrawPixelInfo *> cur_dpi(_cur_dpi, &off);
	DrawVehicleEngine(4, w - 5, w / 2, h / 2, eid, GetEnginePalette(eid, _local_company), EngineImageType::Purchase);
	cur_dpi.Restore();
	disable_anim.Restore();

	int min_x = w, max_x = -1, min_y = h, max_y = -1;
	for (int py = 0; py < h; py++) {
		const uint32_t *row = &buf[static_cast<size_t>(py * w)];
		for (int px = 0; px < w; px++) {
			if ((row[px] & 0xFF000000u) != 0 || row[px] != sentinel) {
				if (px < min_x) min_x = px;
				if (px > max_x) max_x = px;
				if (py < min_y) min_y = py;
				if (py > max_y) max_y = py;
			}
		}
	}
	if (max_x < min_x || max_y < min_y) return;

	min_x = std::max(0, min_x - 2);
	min_y = std::max(0, min_y - 2);
	max_x = std::min(w - 1, max_x + 2);
	max_y = std::min(h - 1, max_y + 2);
	int cw = max_x - min_x + 1;
	int ch = max_y - min_y + 1;

	CachedEngineSprite entry;
	entry.width = cw;
	entry.height = ch;
	entry.argb.resize(static_cast<size_t>(cw * ch));
	for (int py = 0; py < ch; py++) {
		const uint32_t *src_row = &buf[static_cast<size_t>((min_y + py) * w + min_x)];
		jint *dst_row = &entry.argb[static_cast<size_t>(py * cw)];
		for (int px = 0; px < cw; px++) {
			uint32_t v = src_row[px];
			dst_row[px] = (v == sentinel) ? 0 : static_cast<jint>(v | 0xFF000000u);
		}
	}

	std::lock_guard<std::mutex> lock(g_sprite_cache_mutex);
	if (g_sprite_cache_company == comp) {
		g_sprite_cache.emplace(eid.base(), std::move(entry));
	}
}

static void CacheEngineSpritesForType(VehicleType vt)
{
	for (const Engine *e : Engine::IterateType(vt)) {
		if (!IsEngineBuildable(e->index, vt, _local_company)) continue;
		RenderEngineSpriteOnMain(e->index);
	}
	for (const Vehicle *v : Vehicle::Iterate()) {
		if (v->owner == _local_company && v->type == vt && Engine::IsValidID(v->engine_type)) {
			RenderEngineSpriteOnMain(v->engine_type);
		}
	}
}

void AndroidShowIndustryView(int industry_id)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_industry_view_id = industry_id;
}

void AndroidShowDepot(int tile, int type, bool open_buy)
{
	CacheEngineSpritesForType(static_cast<VehicleType>(Clamp(type & 0x3, 0, 3)));
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_depot_tile = tile;
	g_depot_type = (type & 0x3) | (open_buy ? 8 : 0);
}

void AndroidShowVehicleView(int vehicle_id)
{
	if (Vehicle::IsValidID(static_cast<VehicleID>(vehicle_id))) {
		const Vehicle *v = Vehicle::Get(static_cast<VehicleID>(vehicle_id));
		if (Engine::IsValidID(v->engine_type)) RenderEngineSpriteOnMain(v->engine_type);
	}
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_vehicle_tab_request = 0;
	g_vehicle_view_id = vehicle_id;
}

void AndroidShowVehicleTab(int vehicle_id, int tab)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_vehicle_tab_request = tab;
	g_vehicle_view_id = vehicle_id;
}

void AndroidShowSmallMap()
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_smallmap_open = true;
}

void AndroidOpenHudSheet(int sheet_id)
{
	if (sheet_id >= 1 && sheet_id <= 4) {
		CacheEngineSpritesForType(static_cast<VehicleType>(sheet_id - 1));
	}
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_hud_sheet_request = sheet_id;
}

void AndroidShowBridgePicker(int start_tile, int end_tile, int transport_type, int railtype, int roadtype)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_bridge_start = start_tile;
	g_bridge_end = end_tile;
	g_bridge_transport = transport_type;
	g_bridge_railtype = railtype;
	g_bridge_roadtype = roadtype;
	g_bridge_active = true;
}

void AndroidShowLandInfo(int tile)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_land_info_tile = tile;
}

void AndroidShowNews(std::string headline)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_news_text = std::move(headline);
	g_news_active = true;
}

extern Point AndroidScreenToWorldPt(int sx, int sy);
extern void AndroidComputeScreenTargetVector(TileIndex tile, int *out_deg, int *out_dist, bool *out_on_screen);
extern void AndroidInvokePlaceObject();
extern void AndroidCommitSizingPreview();

void AndroidRefreshPreviewEstimate()
{
	if (g_preview_mode == 0 || _thd.place_mode == HT_NONE) {
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		g_preview_can_rotate = false;
		g_preview_is_two_point = false;
		g_preview_cost = -1;
		g_preview_valid = true;
		g_preview_label.clear();
		return;
	}
	Window *cb = _thd.GetCallbackWnd();
	bool two_pt = (cb != nullptr && cb->AndroidUsesTwoPointSizing());
	bool can_rot = (cb != nullptr && cb->AndroidCanRotatePreview());
	int64_t cost = -1;
	bool valid = true;
	std::string lbl;
	if (cb != nullptr && g_preview_tile_a >= 0) {
		TileIndex ta(static_cast<uint32_t>(g_preview_tile_a));
		TileIndex tb = (g_preview_tile_b >= 0) ? TileIndex(static_cast<uint32_t>(g_preview_tile_b)) : ta;
		lbl = cb->AndroidDescribePreview(ta, tb, &cost, &valid);
	}
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_preview_is_two_point = two_pt;
	g_preview_can_rotate = can_rot;
	g_preview_cost = cost;
	g_preview_valid = valid;
	g_preview_label = std::move(lbl);
}

bool AndroidUsePaintDragMode()
{
	return g_touch_paint_drag_mode;
}

bool AndroidCurrentToolUsesDrag()
{
	Window *cb = _thd.GetCallbackWnd();
	return cb != nullptr && cb->AndroidUsesTwoPointSizing();
}

bool AndroidIsTapPreviewSizing()
{
	return g_preview_hold_drag_sizing || (g_preview_mode == 3 && _special_mouse_mode == SpecialMouseMode::Sizing);
}

void AndroidClearHeldDragPreview()
{
	if (_special_mouse_mode == SpecialMouseMode::Sizing) {
		_special_mouse_mode = SpecialMouseMode::None;
		HighLightStyle others = _thd.place_mode & ~(HT_DRAG_MASK | HT_DIR_MASK);
		if ((_thd.next_drawstyle & HT_DRAG_MASK) == HT_RECT) _thd.place_mode = HT_RECT | others;
		else if (_thd.select_method & VPM_SIGNALDIRS) _thd.place_mode = HT_RECT | others;
		else if (_thd.select_method & VPM_RAILDIRS) _thd.place_mode = (_thd.select_method & ~VPM_RAILDIRS) ? _thd.next_drawstyle : (HT_RAIL | others);
		else _thd.place_mode = HT_POINT | others;
		SetTileSelectSize(1, 1);
	}
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_preview_hold_drag_sizing = false;
	g_preview_mode = 0;
	g_preview_tile_a = -1;
	g_preview_tile_b = -1;
	g_preview_cost = -1;
	g_preview_label.clear();
}

void AndroidSetHoldDragSizing(bool hold)
{
	g_preview_hold_drag_sizing = hold;
}

void AndroidFinalizeDragPreview()
{
	g_preview_hold_drag_sizing = false;
	if (_thd.place_mode != HT_NONE && _special_mouse_mode == SpecialMouseMode::Sizing) {
		g_preview_tile_a = static_cast<int>(TileVirtXY(_thd.selstart.x, _thd.selstart.y).base());
		g_preview_tile_b = static_cast<int>(TileVirtXY(_thd.selend.x, _thd.selend.y).base());
		g_preview_mode = 3;
		UpdateTileSelection();
		AndroidRefreshPreviewEstimate();
	}
}

bool AndroidGetLockedPreviewPoint(Point *out_pt, bool *out_suppress)
{
	if (_thd.place_mode != HT_NONE && (!g_touch_paint_drag_mode || !AndroidCurrentToolUsesDrag())) {
		if (g_preview_mode == 1) {
			if (out_pt != nullptr) *out_pt = g_preview_world_pt;
			return true;
		}
		if (g_preview_mode == 0) {
			if (out_suppress != nullptr) *out_suppress = true;
			return false;
		}
	}
	return false;
}

void AndroidOnSetObjectToPlace([[maybe_unused]] HighLightStyle mode)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	if (mode == HT_NONE) {
		g_touch_paint_drag_mode = false;
	}
	g_preview_hold_drag_sizing = false;
	g_preview_mode = 0;
	g_preview_tile_a = -1;
	g_preview_tile_b = -1;
	g_preview_world_pt = {};
	g_preview_can_rotate = false;
	g_preview_is_two_point = false;
	g_preview_valid = true;
	g_preview_cost = -1;
	g_preview_label.clear();
}

bool AndroidOrderPickHandleMapTap(int sx, int sy)
{
	int veh_id;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		veh_id = g_order_pick_vehicle_id;
	}
	if (veh_id < 0) return false;

	Point pt = AndroidScreenToWorldPt(sx, sy);
	if (pt.x == -1) return false;
	TileIndex tile = TileVirtXY(pt.x, pt.y);
	if (!IsValidTile(tile)) return false;

	StationID st_id = StationID::Invalid();
	if (IsTileType(tile, TileType::Station)) {
		st_id = GetStationIndex(tile);
	}
	if (!Station::IsValidID(st_id)) {
		/* Check 1-tile neighborhood around tap for easy touch hit on small bus stops */
		for (int dy = -1; dy <= 1 && !Station::IsValidID(st_id); dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int nx = static_cast<int>(TileX(tile)) + dx;
				int ny = static_cast<int>(TileY(tile)) + dy;
				if (nx >= 0 && ny >= 0 && nx < static_cast<int>(Map::MaxX()) && ny < static_cast<int>(Map::MaxY())) {
					TileIndex nt = TileXY(static_cast<uint>(nx), static_cast<uint>(ny));
					if (IsValidTile(nt) && IsTileType(nt, TileType::Station)) {
						st_id = GetStationIndex(nt);
						break;
					}
				}
			}
		}
	}
	if (!Station::IsValidID(st_id)) return true; // Consumed tap cleanly without triggering map click

	if (Vehicle::IsValidID(static_cast<VehicleID>(veh_id))) {
		const Vehicle *v = Vehicle::Get(static_cast<VehicleID>(veh_id));
		Order order;
		order.MakeGoToStation(st_id);
		Command<Commands::InsertOrder>::Post(STR_ERROR_CAN_T_INSERT_NEW_ORDER, v->tile, v->index, v->GetNumOrders(), order);
	}
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		g_order_pick_vehicle_id = -1;
	}
	return true;
}

bool AndroidPreviewHandleMapTap(int sx, int sy)
{
	if (_thd.place_mode == HT_NONE) return false;

	Window *cb = _thd.GetCallbackWnd();
	bool two_point = (cb != nullptr && cb->AndroidUsesTwoPointSizing());
	if (two_point) {
		/* Prevent accidental false-touch builds on single taps; drag to highlight track/road preview and tap Build */
		return true;
	}

	Point pt = AndroidScreenToWorldPt(sx, sy);
	if (pt.x == -1) return false;
	TileIndex tile = TileVirtXY(pt.x, pt.y);
	if (!IsValidTile(tile)) return false;

	g_preview_world_pt = pt;
	g_preview_tile_a = static_cast<int>(tile.base());
	g_preview_tile_b = g_preview_tile_a;
	g_preview_mode = 1;
	_cursor.UpdateCursorPosition(sx, sy);
	UpdateTileSelection();
	if (_special_mouse_mode == SpecialMouseMode::Presize && cb != nullptr) {
		cb->OnPlacePresize(pt, tile);
	}
	AndroidRefreshPreviewEstimate();
	return true;
}

void AndroidRecordRailBuild(uint32_t start_tile, uint32_t end_tile, int track)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_undo_stack.push_back({0, start_tile, end_tile, track, 0, false, false});
	if (g_undo_stack.size() > 12) g_undo_stack.erase(g_undo_stack.begin());
	UpdateCompassProgress(start_tile, end_tile);
}

void AndroidRecordSingleRail(uint32_t tile, int track)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_undo_stack.push_back({1, tile, tile, track, 0, false, false});
	if (g_undo_stack.size() > 12) g_undo_stack.erase(g_undo_stack.begin());
	UpdateCompassProgress(tile, tile);
}

void AndroidRecordRoadBuild(uint32_t start_tile, uint32_t end_tile, int roadtype, int road_dir, bool start_half, bool end_half)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_undo_stack.push_back({2, start_tile, end_tile, road_dir, roadtype, start_half, end_half});
	if (g_undo_stack.size() > 12) g_undo_stack.erase(g_undo_stack.begin());
	UpdateCompassProgress(start_tile, end_tile);
}

void AndroidRecordCanalBuild(uint32_t start_tile, uint32_t end_tile)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	UpdateCompassProgress(start_tile, end_tile);
}

bool AndroidCompassHandleMapTap(int x, int y)
{
	int mode;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		mode = g_compass_pick_mode;
	}
	if (mode == 0) return false;

	Point pt = AndroidScreenToWorldPt(x, y);
	if (pt.x == -1) return false;
	TileIndex tile = TileVirtXY(pt.x, pt.y);
	if (!IsValidTile(tile)) return false;

	std::lock_guard<std::mutex> lock(g_hud_mutex);
	if (g_compass_pick_mode == 1) {
		g_compass_a_tile = static_cast<int>(tile.base());
		g_compass_a_label = DescribeCompassTile(g_compass_a_tile);
		g_compass_pick_mode = (g_compass_b_tile >= 0) ? 0 : 2;
	} else if (g_compass_pick_mode == 2) {
		g_compass_b_tile = static_cast<int>(tile.base());
		g_compass_b_label = DescribeCompassTile(g_compass_b_tile);
		g_compass_pick_mode = 0;
	}
	if (g_compass_a_tile >= 0 || g_compass_b_tile >= 0) {
		if (g_compass_a_tile >= 0 && g_compass_b_tile >= 0) {
			g_compass_head_tile = g_compass_swapped ? g_compass_b_tile : g_compass_a_tile;
			g_compass_target_tile = g_compass_swapped ? g_compass_a_tile : g_compass_b_tile;
			g_compass_dir = ComputeIsoCardinalDir(g_compass_head_tile, g_compass_target_tile);
		}
		g_compass_active = true;
	}
	return true;
}

void AndroidUpdateHudSnapshot()
{
	std::array<jlong, 53> state{};
	state[0] = static_cast<jlong>(_game_mode);
	state[1] = _pause_mode.Any() ? 1 : 0;
	state[2] = (_game_speed != 100) ? 1 : 0;

	if (_game_mode == GameMode::Normal && Company::IsValidID(_local_company)) {
		const Company *c = Company::Get(_local_company);
		state[3] = static_cast<jlong>(c->money);
	}

	TimerGameCalendar::YearMonthDay ymd = TimerGameCalendar::ConvertDateToYMD(TimerGameCalendar::date);
	state[4] = static_cast<jlong>(ymd.year.base());
	state[5] = static_cast<jlong>(ymd.month + 1);
	state[6] = static_cast<jlong>(ymd.day);
	state[7] = (_thd.place_mode != HT_NONE) ? 1 : 0;
	state[8] = HasOpenDialogWindow() ? 1 : 0;
	state[9] = 0; /* Telemetry survey disabled on Android */

	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		state[10] = g_confirm_active ? 1 : 0;
		jlong err_flags = 0;
		if (g_error_active) {
			err_flags |= 1;
			if (g_error_critical) err_flags |= 2;
			if (g_error_x != 0 || g_error_y != 0) err_flags |= 4;
		}
		state[14] = err_flags;
		state[15] = g_query_active ? 1 : 0;
		state[16] = g_text_input_active ? 1 : 0;
		state[17] = static_cast<jlong>(g_saveload_mode);
		state[18] = static_cast<jlong>(_all_grfs.size());
		state[19] = (FindWindowById(WindowClass::BuildStation, TransportType::Rail) != nullptr) ? 1 : 0;
		state[20] = (FindWindowById(WindowClass::BuildSignal, 0) != nullptr) ? 1 : 0;
		state[21] = static_cast<jlong>(g_station_view_id);
		state[22] = static_cast<jlong>(g_town_view_id);
		state[23] = static_cast<jlong>(g_industry_view_id);
		state[24] = static_cast<jlong>(g_depot_tile);
		state[25] = static_cast<jlong>(g_depot_type);
		state[26] = static_cast<jlong>(g_vehicle_view_id);
		state[27] = g_bridge_active ? 1 : 0;
		state[28] = (FindRoadStationWindow() != nullptr) ? 1 : 0;

		jlong dep_mode = 0;
		jlong dep_sel = 0;
		if (Window *wd = FindWindowById(WindowClass::BuildDepot, TransportType::Rail); wd != nullptr) {
			dep_mode = 1;
			for (int i = 0; i < 4; i++) if (wd->IsWidgetLowered(WID_BRAD_DEPOT_NE + i)) dep_sel = i;
		} else if (Window *wd = FindWindowById(WindowClass::BuildDepot, TransportType::Road); wd != nullptr) {
			dep_mode = 2;
			for (int i = 0; i < 4; i++) if (wd->IsWidgetLowered(WID_BROD_DEPOT_NE + i)) dep_sel = i;
		} else if (Window *wd = FindWindowById(WindowClass::BuildDepot, TransportType::Water); wd != nullptr) {
			dep_mode = 3;
			dep_sel = wd->IsWidgetLowered(WID_BDD_Y) ? 1 : 0;
		}
		state[29] = dep_mode;
		state[30] = dep_sel;
		state[31] = static_cast<jlong>(g_land_info_tile);
		state[32] = (FindWindowById(WindowClass::ModalProgress, 0) != nullptr) ? 1 : 0;
		state[33] = (FindWindowById(WindowClass::BuildStation, TransportType::Air) != nullptr) ? 1 : 0;
		state[34] = static_cast<jlong>(g_undo_stack.size());
		state[35] = static_cast<jlong>(g_compass_pick_mode);
		state[36] = g_compass_active ? 1 : 0;
		state[37] = static_cast<jlong>(g_compass_dir);
		state[38] = g_compass_swapped ? 1 : 0;
		state[39] = g_news_active ? 1 : 0;
		if (_thd.place_mode == HT_NONE && g_preview_mode != 0) {
			g_preview_mode = 0;
			g_preview_tile_a = -1;
			g_preview_tile_b = -1;
			g_preview_cost = -1;
			g_preview_label.clear();
		}
		state[40] = static_cast<jlong>(g_preview_mode);
		jlong prev_flags = 0;
		bool two_pt_now = g_preview_is_two_point;
		if (_thd.place_mode != HT_NONE) {
			if (Window *cb = _thd.GetCallbackWnd(); cb != nullptr) {
				two_pt_now = cb->AndroidUsesTwoPointSizing();
			}
		} else {
			two_pt_now = false;
		}
		if (g_preview_can_rotate) prev_flags |= 1;
		if (g_preview_valid) prev_flags |= 2;
		if (g_touch_paint_drag_mode) prev_flags |= 4;
		if (two_pt_now) prev_flags |= 8;
		state[41] = prev_flags;
		state[42] = static_cast<jlong>(g_preview_cost);
		state[43] = g_smallmap_open ? 1 : 0;
		state[44] = static_cast<jlong>(g_hud_sheet_request);
		state[45] = static_cast<jlong>(g_vehicle_tab_request);
		state[46] = static_cast<jlong>(g_order_pick_vehicle_id);
		jlong st_packed = 0;
		if (Window *ws = FindWindowById(WindowClass::BuildStation, TransportType::Rail); ws != nullptr) {
			int dir_y = ws->IsWidgetLowered(WID_BRAS_PLATFORM_DIR_Y) ? 1 : 0;
			int trk = Clamp(static_cast<int>(_settings_client.gui.station_numtracks), 1, 7);
			int len = Clamp(static_cast<int>(_settings_client.gui.station_platlength), 1, 7);
			int drg = _settings_client.gui.station_dragdrop ? 1 : 0;
			int cov = _settings_client.gui.station_show_coverage ? 1 : 0;
			st_packed |= dir_y | (trk << 1) | (len << 4) | (drg << 7) | (cov << 8);
		}
		if (Window *wrs = FindRoadStationWindow(); wrs != nullptr) {
			int rdir = 0;
			for (int i = 0; i < 6; i++) {
				if (wrs->IsWidgetLowered(WID_BROS_STATION_NE + i)) { rdir = i; break; }
			}
			int rcov = _settings_client.gui.station_show_coverage ? 1 : 0;
			st_packed |= (rdir << 9) | (rcov << 12);
		}
		state[47] = st_packed;

		auto pack_compass_vec = [](int tile_idx) -> jlong {
			if (tile_idx < 0 || !IsValidTile(static_cast<uint32_t>(tile_idx))) return 0;
			int deg = 0, dist = 0;
			bool on_screen = false;
			AndroidComputeScreenTargetVector(TileIndex(static_cast<uint32_t>(tile_idx)), &deg, &dist, &on_screen);
			return 1LL | (on_screen ? 2LL : 0LL) | (static_cast<jlong>(deg & 0x1FF) << 2) | (static_cast<jlong>(Clamp(dist, 0, 65535)) << 11);
		};
		state[48] = pack_compass_vec(g_compass_a_tile);
		state[49] = pack_compass_vec(g_compass_b_tile);
		state[50] = static_cast<jlong>(g_compass_a_tile);
		state[51] = static_cast<jlong>(g_compass_b_tile);
		state[52] = static_cast<jlong>(g_highlight_industry_id.load(std::memory_order_relaxed));
		g_compass_active = (g_compass_a_tile >= 0 || g_compass_b_tile >= 0);
		state[36] = g_compass_active ? 1 : 0;
		g_hud_state = state;
	}

	/* Periodically refresh online content snapshot when BaNaNaS list is populated. */
	static size_t last_tick = 0;
	if ((++last_tick % 4) == 0) {
		std::vector<CachedContentItem> items;
		jlong selected_count = 0;
		for (const ContentInfo &ci : _network_content_client.Info()) {
			if (ci.state == ContentInfo::State::Selected || ci.state == ContentInfo::State::Autoselected) {
				selected_count++;
			}
			items.push_back({
				static_cast<uint32_t>(ci.id),
				static_cast<uint8_t>(ci.type),
				static_cast<uint8_t>(ci.state),
				ci.filesize,
				ci.name,
				ci.version,
				ci.description
			});
		}
		{
			std::lock_guard<std::mutex> clock(g_content_mutex);
			g_content_cache = std::move(items);
		}
		if (selected_count == 0) g_content_downloading = false;
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		g_hud_state[11] = static_cast<jlong>(_network_content_client.Info().size());
		g_hud_state[12] = selected_count;
		g_hud_state[13] = g_content_downloading ? 1 : 0;
	}
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetHudState(JNIEnv *env, jobject /* thiz */)
{
	/* Packed state: 53 longs */
	std::array<jlong, 53> state{};
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		state = g_hud_state;
	}

	jlongArray arr = env->NewLongArray(53);
	if (arr != nullptr) {
		env->SetLongArrayRegion(arr, 0, 53, state.data());
	}
	return arr;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetConfirmText(JNIEnv *env, jobject /* thiz */)
{
	std::string cap, msg;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		cap = g_confirm_caption;
		msg = g_confirm_message;
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(2, str_cls, nullptr);
	if (arr != nullptr) {
		env->SetObjectArrayElement(arr, 0, env->NewStringUTF(cap.c_str()));
		env->SetObjectArrayElement(arr, 1, env->NewStringUTF(msg.c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeResolveConfirm(JNIEnv * /* env */, jobject /* thiz */, jboolean apply)
{
	std::function<void()> cb;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		cb = apply ? std::move(g_confirm_apply) : std::move(g_confirm_cancel);
		g_confirm_apply = nullptr;
		g_confirm_cancel = nullptr;
		g_confirm_active = false;
	}
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd != nullptr && cb) {
		vd->QueueOnMainThread(std::move(cb));
	}
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeStartNewGame(
	JNIEnv * /* env */, jobject /* thiz */,
	jint climate, jint map_log2, jint terrain, jint towns, jint industries)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;

	vd->QueueOnMainThread([climate, map_log2, terrain, towns, industries]() {
		_settings_newgame.game_creation.landscape = static_cast<LandscapeType>(Clamp(climate, 0, 3));
		uint8_t size_log2 = static_cast<uint8_t>(Clamp(map_log2, 6, 11));
		_settings_newgame.game_creation.map_x = size_log2;
		_settings_newgame.game_creation.map_y = size_log2;
		_settings_newgame.difficulty.terrain_type = static_cast<GenworldMaxHeight>(Clamp(terrain, 0, 4));
		_settings_newgame.difficulty.number_towns = static_cast<uint8_t>(Clamp(towns, 0, 3));
		_settings_newgame.difficulty.industry_density = static_cast<IndustryDensity>(Clamp(industries, 1, 5));
		StartNewGameWithoutGUI(InteractiveRandom());
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeSetSurveyChoice(JNIEnv * /* env */, jobject /* thiz */, jboolean allow)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;

	vd->QueueOnMainThread([allow]() {
		_settings_client.network.participate_survey = allow ? ParticipateSurvey::Yes : ParticipateSurvey::No;
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeSelectBuildTool(JNIEnv * /* env */, jobject /* thiz */, jint category, jint widget_id)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;

	vd->QueueOnMainThread([category, widget_id]() {
		Window *w = nullptr;
		switch (category) {
			case 0: w = ShowBuildRailToolbar(_last_built_railtype); break;
			case 1: w = ShowBuildRoadToolbar(_last_built_roadtype); break;
			case 2: w = ShowBuildRoadToolbar(_last_built_tramtype); break;
			case 3: w = ShowBuildDocksToolbar(); break;
			case 4: w = ShowBuildAirToolbar(); break;
			case 5: w = ShowTerraformToolbar(); break;
			default: break;
		}
		if (category == 0 && widget_id == 9 && !g_station_drag_user_chosen) {
			_settings_client.gui.station_dragdrop = false;
			if (_settings_client.gui.station_numtracks < 1 || _settings_client.gui.station_numtracks > 7) _settings_client.gui.station_numtracks = 1;
			if (_settings_client.gui.station_platlength < 1 || _settings_client.gui.station_platlength > 7) _settings_client.gui.station_platlength = 3;
		}
		if (w != nullptr && widget_id >= 0) {
			bool is_modifier = (category == 0 && widget_id == 13) ||
					((category == 1 || category == 2) && (widget_id == 12 || widget_id == 9));
			if (!is_modifier) {
				g_touch_paint_drag_mode = false;
			}
			if (is_modifier || !w->IsWidgetLowered(widget_id) || _thd.place_mode == HT_NONE) {
				w->OnClick({0, 0}, widget_id, 1);
			}
		}
	});
}

extern "C" JNIEXPORT jintArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetSettings(JNIEnv *env, jobject /* thiz */)
{
	jint vals[7] = {
		static_cast<jint>(_settings_client.music.effect_vol),
		static_cast<jint>(_settings_client.music.music_vol),
		static_cast<jint>(_gui_scale_cfg),
		_settings_client.gui.smooth_scroll ? 1 : 0,
		_settings_client.gui.station_show_coverage ? 1 : 0,
		static_cast<jint>(_settings_client.gui.autosave_interval),
		(_settings_client.network.participate_survey == ParticipateSurvey::Yes) ? 1 : 0
	};
	jintArray arr = env->NewIntArray(7);
	if (arr != nullptr) {
		env->SetIntArrayRegion(arr, 0, 7, vals);
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeApplySettings(
	JNIEnv * /* env */, jobject /* thiz */,
	jint effect_vol, jint music_vol, jint gui_scale_cfg,
	jboolean smooth_scroll, jboolean show_coverage, jint autosave_interval, jboolean survey_yes)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;

	vd->QueueOnMainThread([=]() {
		_settings_client.music.effect_vol = static_cast<uint8_t>(Clamp(effect_vol, 0, 127));
		_settings_client.music.music_vol = static_cast<uint8_t>(Clamp(music_vol, 0, 127));
		_settings_client.gui.smooth_scroll = smooth_scroll;
		_settings_client.gui.station_show_coverage = show_coverage;
		_settings_client.gui.autosave_interval = static_cast<uint32_t>(std::max(0, autosave_interval));
		_settings_client.network.participate_survey = survey_yes ? ParticipateSurvey::Yes : ParticipateSurvey::No;

		if (_gui_scale_cfg != gui_scale_cfg) {
			_gui_scale_cfg = gui_scale_cfg;
			if (AdjustGUIZoom(false)) {
				ReInitAllWindows(true);
			}
		}
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeRequestOnlineContent(JNIEnv * /* env */, jobject /* thiz */)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;

	vd->QueueOnMainThread([]() {
		if (_network_content_client.Info().empty()) {
			_network_content_client.RequestContentList(ContentType::End);
		}
	});
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeSearchOnlineContent(JNIEnv *env, jobject /* thiz */, jstring jquery, jint max_results)
{
	const char *qchars = jquery != nullptr ? env->GetStringUTFChars(jquery, nullptr) : nullptr;
	std::string query = qchars != nullptr ? qchars : "";
	if (qchars != nullptr) env->ReleaseStringUTFChars(jquery, qchars);

	std::vector<std::string> matches;
	{
		std::lock_guard<std::mutex> lock(g_content_mutex);
		for (const auto &item : g_content_cache) {
			if (!query.empty() && !ContainsIgnoreCase(item.name, query) && !ContainsIgnoreCase(item.description, query)) {
				continue;
			}
			/* Pack as "id|type|state|filesize|name|version" */
			std::string clean_name = item.name;
			std::replace(clean_name.begin(), clean_name.end(), '|', ' ');
			matches.push_back(fmt::format("{}|{}|{}|{}|{}|{}",
				item.id, item.type, item.state, item.filesize, clean_name, item.version));
			if (static_cast<int>(matches.size()) >= max_results) break;
		}
	}

	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(matches.size()), str_cls, nullptr);
	for (jsize i = 0; i < static_cast<jsize>(matches.size()); ++i) {
		env->SetObjectArrayElement(arr, i, env->NewStringUTF(matches[i].c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeToggleContentItem(JNIEnv * /* env */, jobject /* thiz */, jint content_id)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;

	vd->QueueOnMainThread([content_id]() {
		for (const ContentInfo &ci : _network_content_client.Info()) {
			if (ci.id == static_cast<ContentID>(content_id)) {
				_network_content_client.ToggleSelectedState(ci);
				break;
			}
		}
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeDownloadSelectedContent(JNIEnv * /* env */, jobject /* thiz */)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;

	vd->QueueOnMainThread([]() {
		uint files = 0;
		uint64_t bytes = 0;
		g_content_downloading = true;
		_network_content_client.DownloadSelectedContent(files, bytes);
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeInstallPreset(JNIEnv *env, jobject /* thiz */, jobjectArray jkeywords)
{
	std::vector<std::string> keywords;
	if (jkeywords != nullptr) {
		jsize count = env->GetArrayLength(jkeywords);
		for (jsize i = 0; i < count; ++i) {
			jstring js = static_cast<jstring>(env->GetObjectArrayElement(jkeywords, i));
			if (js != nullptr) {
				const char *chars = env->GetStringUTFChars(js, nullptr);
				if (chars != nullptr) {
					keywords.emplace_back(chars);
					env->ReleaseStringUTFChars(js, chars);
				}
				env->DeleteLocalRef(js);
			}
		}
	}

	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;

	vd->QueueOnMainThread([keywords = std::move(keywords)]() {
		if (_network_content_client.Info().empty()) {
			_network_content_client.RequestContentList(ContentType::End);
			return;
		}
		for (const auto &kw : keywords) {
			for (const ContentInfo &ci : _network_content_client.Info()) {
				if ((ci.type == ContentType::NewGRF || ci.type == ContentType::BaseGraphics) &&
						ContainsIgnoreCase(ci.name, kw)) {
					_network_content_client.Select(ci.id);
					break;
				}
			}
		}
		uint files = 0;
		uint64_t bytes = 0;
		g_content_downloading = true;
		_network_content_client.DownloadSelectedContent(files, bytes);
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeDispatchAction(JNIEnv * /* env */, jobject /* thiz */, jint action_id)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;

	vd->QueueOnMainThread([action_id]() {
		__android_log_print(ANDROID_LOG_INFO, "OpenTTD-JNI", "Dispatching action %d", action_id);
		switch (action_id) {
			case ACTION_NEW_GAME:
				__android_log_print(ANDROID_LOG_INFO, "OpenTTD-JNI", "Calling ShowGenerateLandscape()");
				ShowGenerateLandscape();
				__android_log_print(ANDROID_LOG_INFO, "OpenTTD-JNI", "Returned from ShowGenerateLandscape()");
				break;
			case ACTION_LOAD_GAME:
				ShowSaveLoadDialog(AbstractFileType::Savegame, SaveLoadOperation::Load);
				break;
			case ACTION_GAME_OPTIONS:
				ShowGameOptions();
				break;
			case ACTION_ONLINE_CONTENT:
				ShowNetworkContentListWindow(nullptr, ContentType::End);
				break;
			case ACTION_TOGGLE_PAUSE:
				Command<Commands::Pause>::Post(PauseMode::Normal, _pause_mode.None());
				break;
			case ACTION_TOGGLE_FAST_FORWARD:
				ChangeGameSpeed(_game_speed == 100);
				break;
			case ACTION_SAVE_GAME:
				ShowSaveLoadDialog(AbstractFileType::Savegame, SaveLoadOperation::Save);
				break;
			case ACTION_OPEN_RAIL:
				ShowBuildRailToolbar(_last_built_railtype);
				break;
			case ACTION_OPEN_ROAD:
				ShowBuildRoadToolbar(_last_built_roadtype);
				break;
			case ACTION_OPEN_TRAM:
				ShowBuildRoadToolbar(_last_built_tramtype);
				break;
			case ACTION_OPEN_DOCK:
				ShowBuildDocksToolbar();
				break;
			case ACTION_OPEN_AIRPORT:
				ShowBuildAirToolbar();
				break;
			case ACTION_OPEN_TERRAFORM:
				ShowTerraformToolbar();
				break;
			case ACTION_OPEN_TRAINS:
				ShowVehicleListWindow(_local_company, VehicleType::Train);
				break;
			case ACTION_OPEN_ROAD_VEHS:
				ShowVehicleListWindow(_local_company, VehicleType::Road);
				break;
			case ACTION_OPEN_SHIPS:
				ShowVehicleListWindow(_local_company, VehicleType::Ship);
				break;
			case ACTION_OPEN_AIRCRAFT:
				ShowVehicleListWindow(_local_company, VehicleType::Aircraft);
				break;
			case ACTION_OPEN_STATIONS:
				ShowCompanyStations(_local_company);
				break;
			case ACTION_OPEN_FINANCES:
				ShowCompanyFinances(_local_company);
				break;
			case ACTION_OPEN_TOWNS:
				ShowTownDirectory();
				break;
			case ACTION_OPEN_INDUSTRIES:
				ShowIndustryDirectory();
				break;
			case ACTION_OPEN_MAP:
				ShowSmallMap();
				break;
			case ACTION_ZOOM_IN:
				if (Window *w = GetMainWindow(); w != nullptr) DoZoomInOutWindow(ZOOM_IN, w);
				break;
			case ACTION_ZOOM_OUT:
				if (Window *w = GetMainWindow(); w != nullptr) DoZoomInOutWindow(ZOOM_OUT, w);
				break;
			case ACTION_CANCEL_TOOL:
				ResetObjectToPlace();
				break;
			case ACTION_CLOSE_TOP_WINDOW:
				for (Window *w : Window::Iterate()) {
					if (w->window_class != WindowClass::MainWindow &&
							w->window_class != WindowClass::MainToolbar &&
							w->window_class != WindowClass::Statusbar &&
							w->window_class != WindowClass::SelectGame &&
							w->window_class != WindowClass::ToolTips) {
						w->Close();
						break;
					}
				}
				break;
			default:
				break;
		}
	});
}

/* ==================== Modern Popup & Management Bridges ==================== */

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetErrorText(JNIEnv *env, jobject /* thiz */)
{
	std::string s, d, e;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		s = g_error_summary;
		d = g_error_detailed;
		e = g_error_extra;
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(3, str_cls, nullptr);
	if (arr != nullptr) {
		env->SetObjectArrayElement(arr, 0, env->NewStringUTF(s.c_str()));
		env->SetObjectArrayElement(arr, 1, env->NewStringUTF(d.c_str()));
		env->SetObjectArrayElement(arr, 2, env->NewStringUTF(e.c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeDismissError(JNIEnv * /* env */, jobject /* thiz */, jboolean locate)
{
	int x = 0, y = 0;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		x = g_error_x;
		y = g_error_y;
		g_error_active = false;
	}
	if (locate && (x != 0 || y != 0)) {
		VideoDriver *vd = VideoDriver::GetInstance();
		if (vd != nullptr) {
			vd->QueueOnMainThread([x, y]() {
				ScrollMainWindowTo(x, y);
			});
		}
	}
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetQueryText(JNIEnv *env, jobject /* thiz */)
{
	std::string cap, msg;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		cap = g_query_caption;
		msg = g_query_message;
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(2, str_cls, nullptr);
	if (arr != nullptr) {
		env->SetObjectArrayElement(arr, 0, env->NewStringUTF(cap.c_str()));
		env->SetObjectArrayElement(arr, 1, env->NewStringUTF(msg.c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeResolveQuery(JNIEnv * /* env */, jobject /* thiz */, jboolean yes)
{
	WindowClass pcls;
	WindowNumber pnum;
	void (*cb)(Window *, bool) = nullptr;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		pcls = g_query_parent_class;
		pnum = g_query_parent_number;
		cb = g_query_callback;
		g_query_callback = nullptr;
		g_query_active = false;
	}
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd != nullptr && cb != nullptr) {
		vd->QueueOnMainThread([pcls, pnum, cb, yes]() {
			Window *w = FindWindowById(pcls, pnum);
			cb(w, yes);
		});
	}
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetTextInputInfo(JNIEnv *env, jobject /* thiz */)
{
	std::string cap, init;
	uint maxsize;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		cap = g_text_input_caption;
		init = g_text_input_initial;
		maxsize = g_text_input_maxsize;
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(3, str_cls, nullptr);
	if (arr != nullptr) {
		env->SetObjectArrayElement(arr, 0, env->NewStringUTF(cap.c_str()));
		env->SetObjectArrayElement(arr, 1, env->NewStringUTF(init.c_str()));
		env->SetObjectArrayElement(arr, 2, env->NewStringUTF(fmt::format("{}", maxsize).c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeResolveTextInput(JNIEnv *env, jobject /* thiz */, jboolean ok, jstring text)
{
	WindowClass pcls;
	WindowNumber pnum;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		pcls = g_text_input_parent_class;
		pnum = g_text_input_parent_number;
		g_text_input_active = false;
	}
	std::string str_val;
	if (ok && text != nullptr) {
		const char *chars = env->GetStringUTFChars(text, nullptr);
		if (chars != nullptr) {
			str_val = chars;
			env->ReleaseStringUTFChars(text, chars);
		}
	}
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd != nullptr) {
		vd->QueueOnMainThread([pcls, pnum, ok, str_val]() {
			Window *w = FindWindowById(pcls, pnum);
			if (w != nullptr) {
				if (ok) {
					w->OnQueryTextFinished(std::optional<std::string>(str_val));
				} else {
					w->OnQueryTextFinished(std::nullopt);
				}
			}
		});
	}
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeCloseSaveLoad(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_saveload_mode = 0;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetSaveGames(JNIEnv *env, jobject /* thiz */)
{
	std::vector<std::string> rows;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		g_saveload_files.clear();
		g_saveload_files.BuildFileList(AbstractFileType::Savegame, SaveLoadOperation::Load, false);
		for (size_t i = 0; i < g_saveload_files.size(); i++) {
			const FiosItem &item = g_saveload_files[i];
			if (item.type != FIOS_TYPE_FILE && item.type != FIOS_TYPE_OLDFILE) continue;
			std::string title = item.title.GetDecodedString();
			if (title.empty()) title = item.name;
			rows.push_back(fmt::format("{}\t{}\t{}", i, title, item.name));
		}
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) {
		env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeLoadSaveGame(JNIEnv * /* env */, jobject /* thiz */, jint index)
{
	FiosItem chosen;
	bool valid = false;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		if (index >= 0 && static_cast<size_t>(index) < g_saveload_files.size()) {
			chosen = g_saveload_files[static_cast<size_t>(index)];
			valid = true;
		}
		g_saveload_mode = 0;
	}
	if (!valid) return;
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd != nullptr) {
		vd->QueueOnMainThread([chosen]() {
			_file_to_saveload.Set(chosen);
			_switch_mode = (_game_mode == GameMode::Editor) ? SwitchMode::LoadScenario : SwitchMode::LoadGame;
		});
	}
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeSaveGame(JNIEnv *env, jobject /* thiz */, jstring name)
{
	if (name == nullptr) return;
	const char *chars = env->GetStringUTFChars(name, nullptr);
	std::string sname = chars ? chars : "";
	if (chars != nullptr) env->ReleaseStringUTFChars(name, chars);
	if (sname.empty()) return;

	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		g_saveload_mode = 0;
	}
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd != nullptr) {
		vd->QueueOnMainThread([sname]() {
			_file_to_saveload.name = FiosMakeSavegameName(sname);
			_switch_mode = SwitchMode::SaveGame;
		});
	}
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeDeleteSaveGame(JNIEnv * /* env */, jobject /* thiz */, jint index)
{
	std::string path;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		if (index >= 0 && static_cast<size_t>(index) < g_saveload_files.size()) {
			path = g_saveload_files[static_cast<size_t>(index)].name;
		}
	}
	if (!path.empty()) {
		FioRemove(path);
	}
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetFinances(JNIEnv *env, jobject /* thiz */)
{
	std::vector<std::string> fields(11, "0");
	if (_game_mode == GameMode::Normal && Company::IsValidID(_local_company)) {
		const Company *c = Company::Get(_local_company);
		const Expenses &exp = c->yearly_expenses[0];
		Money total_profit = 0;
		for (Money m : exp) total_profit += m;

		fields[0] = fmt::format("Company #{}", _local_company.base() + 1);
		fields[1] = fmt::format("{}", static_cast<int64_t>(c->money));
		fields[2] = fmt::format("{}", static_cast<int64_t>(c->current_loan));
		fields[3] = fmt::format("{}", static_cast<int64_t>(c->GetMaxLoan()));
		fields[4] = fmt::format("{}", LOAN_INTERVAL);
		fields[5] = fmt::format("{}", static_cast<int64_t>(exp[ExpensesType::TrainRevenue] + exp[ExpensesType::TrainRun]));
		fields[6] = fmt::format("{}", static_cast<int64_t>(exp[ExpensesType::RoadVehRevenue] + exp[ExpensesType::RoadVehRun]));
		fields[7] = fmt::format("{}", static_cast<int64_t>(exp[ExpensesType::ShipRevenue] + exp[ExpensesType::ShipRun]));
		fields[8] = fmt::format("{}", static_cast<int64_t>(exp[ExpensesType::AircraftRevenue] + exp[ExpensesType::AircraftRun]));
		fields[9] = fmt::format("{}", static_cast<int64_t>(exp[ExpensesType::Construction] + exp[ExpensesType::Property] + exp[ExpensesType::LoanInterest] + exp[ExpensesType::Other]));
		fields[10] = fmt::format("{}", static_cast<int64_t>(total_profit));
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(fields.size()), str_cls, nullptr);
	for (size_t i = 0; i < fields.size(); i++) {
		env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(fields[i].c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeLoanAction(JNIEnv * /* env */, jobject /* thiz */, jboolean increase)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([increase]() {
		if (increase) {
			Command<Commands::IncreaseLoan>::Post(LoanCommand::Interval, 0);
		} else {
			Command<Commands::DecreaseLoan>::Post(LoanCommand::Interval, 0);
		}
	});
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetTowns(JNIEnv *env, jobject /* thiz */)
{
	std::vector<std::tuple<uint32_t, std::string, uint32_t, TileIndex>> list;
	for (const Town *t : Town::Iterate()) {
		list.emplace_back(t->cache.population, t->GetCachedName(), t->index.base(), t->xy);
	}
	std::sort(list.begin(), list.end(), [](const auto &a, const auto &b) {
		return std::get<0>(a) > std::get<0>(b);
	});
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(list.size()), str_cls, nullptr);
	for (size_t i = 0; i < list.size(); i++) {
		std::string row = fmt::format("{}\t{}\t{}\t{}",
			std::get<2>(list[i]),
			std::get<1>(list[i]),
			std::get<0>(list[i]),
			std::get<3>(list[i]).base());
		env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(row.c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetIndustries(JNIEnv *env, jobject /* thiz */)
{
	std::vector<std::string> rows;
	for (const Industry *ind : Industry::Iterate()) {
		rows.push_back(fmt::format("{}\t{}\t{}",
			ind->index.base(),
			ind->GetCachedName(),
			ind->location.tile.base()));
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) {
		env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetFleet(JNIEnv *env, jobject /* thiz */, jint type)
{
	std::vector<std::string> rows;
	if (type == 4) {
		for (const Station *st : Station::Iterate()) {
			if (st->owner != _local_company) continue;
			rows.push_back(fmt::format("{}\t{}\tStation\t0\t{}\t-1",
				st->index.base(),
				st->GetCachedName(),
				st->xy.base()));
		}
	} else {
		VehicleType vt = static_cast<VehicleType>(Clamp(type, 0, 3));
		for (const Vehicle *v : Vehicle::Iterate()) {
			if (v->owner != _local_company || v->type != vt || !v->IsPrimaryVehicle()) continue;
			std::string status = v->vehstatus.Test(VehState::Crashed) ? "Crashed"
				: (v->vehstatus.Test(VehState::Stopped) ? "Stopped" : "Running");
			std::string vname = v->name.empty() ? fmt::format("#{}", v->unitnumber) : v->name;
			rows.push_back(fmt::format("{}\t{}\t{}\t{}\t{}\t{}",
				v->index.base(),
				vname,
				status,
				static_cast<int64_t>(v->GetDisplayProfitThisYear()),
				v->tile.base(),
				Engine::IsValidID(v->engine_type) ? static_cast<int>(v->engine_type.base()) : -1));
		}
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) {
		env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeJumpToTile(JNIEnv * /* env */, jobject /* thiz */, jint tile)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([tile]() {
		if (tile >= 0) {
			ScrollMainWindowToTile(TileIndex(static_cast<uint32_t>(tile)), true);
		}
	});
}

void ShowStationViewWindow(StationID station);

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeOpenClassicEntity(JNIEnv * /* env */, jobject /* thiz */, jint type, jint id)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([type, id]() {
		if (type == 4) {
			if (Station::IsValidID(static_cast<StationID>(id))) {
				ShowStationViewWindow(static_cast<StationID>(id));
			}
		} else {
			if (Vehicle::IsValidID(static_cast<VehicleID>(id))) {
				ShowVehicleViewWindow(Vehicle::Get(static_cast<VehicleID>(id)));
			}
		}
	});
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetNewGRFs(JNIEnv *env, jobject /* thiz */)
{
	std::vector<std::string> rows;
	for (size_t i = 0; i < _all_grfs.size(); i++) {
		const auto &grf = _all_grfs[i];
		bool active = false;
		for (const auto &cfg : _grfconfig_newgame) {
			if (cfg->ident.grfid == grf->ident.grfid && cfg->ident.md5sum == grf->ident.md5sum) {
				active = true;
				break;
			}
		}
		std::string name = grf->GetName();
		rows.push_back(fmt::format("{}\t{}\t{}", i, name, active ? "1" : "0"));
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) {
		env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeToggleNewGRF(JNIEnv * /* env */, jobject /* thiz */, jint index)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([index]() {
		if (index < 0 || static_cast<size_t>(index) >= _all_grfs.size()) return;
		const auto &grf = _all_grfs[static_cast<size_t>(index)];
		auto it = std::find_if(_grfconfig_newgame.begin(), _grfconfig_newgame.end(), [&](const auto &cfg) {
			return cfg->ident.grfid == grf->ident.grfid && cfg->ident.md5sum == grf->ident.md5sum;
		});
		if (it != _grfconfig_newgame.end()) {
			_grfconfig_newgame.erase(it);
		} else {
			_grfconfig_newgame.push_back(std::make_unique<GRFConfig>(*grf));
		}
	});
}

extern "C" JNIEXPORT jintArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetRailStationState(JNIEnv *env, jobject /* thiz */)
{
	jint vals[5] = {
		0,
		Clamp(static_cast<jint>(_settings_client.gui.station_numtracks), 1, 7),
		Clamp(static_cast<jint>(_settings_client.gui.station_platlength), 1, 7),
		_settings_client.gui.station_dragdrop ? 1 : 0,
		_settings_client.gui.station_show_coverage ? 1 : 0
	};
	Window *w = FindWindowById(WindowClass::BuildStation, TransportType::Rail);
	if (w != nullptr) {
		vals[0] = w->IsWidgetLowered(WID_BRAS_PLATFORM_DIR_Y) ? 1 : 0;
	}
	jintArray arr = env->NewIntArray(5);
	if (arr != nullptr) env->SetIntArrayRegion(arr, 0, 5, vals);
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeClickRailStationWidget(JNIEnv * /* env */, jobject /* thiz */, jint wid)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([wid]() {
		Window *w = FindWindowById(WindowClass::BuildStation, TransportType::Rail);
		if (w != nullptr) {
			bool was_drag = _settings_client.gui.station_dragdrop;
			if (wid == WID_BRAS_PLATFORM_DRAG_N_DROP) {
				g_station_drag_user_chosen = !was_drag;
			} else if (wid >= WID_BRAS_PLATFORM_NUM_1 && wid <= WID_BRAS_PLATFORM_LEN_7) {
				g_station_drag_user_chosen = false;
			}
			w->OnClick({0, 0}, wid, 1);
			if (was_drag != _settings_client.gui.station_dragdrop) {
				_special_mouse_mode = SpecialMouseMode::None;
				HighLightStyle others = _thd.place_mode & ~(HT_DRAG_MASK | HT_DIR_MASK);
				_thd.place_mode = HT_RECT | others;
				if (!_settings_client.gui.station_dragdrop && g_preview_tile_a >= 0) {
					g_preview_mode = 1;
					g_preview_tile_b = g_preview_tile_a;
				} else {
					g_preview_mode = 0;
					g_preview_tile_a = -1;
					g_preview_tile_b = -1;
				}
			}
			UpdateTileSelection();
			AndroidRefreshPreviewEstimate();
		}
	});
}

extern "C" JNIEXPORT jintArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetSignalState(JNIEnv *env, jobject /* thiz */)
{
	jint vals[3] = {static_cast<jint>(_settings_client.gui.default_signal_type), 0, static_cast<jint>(_settings_client.gui.drag_signals_density)};
	Window *w = FindWindowById(WindowClass::BuildSignal, 0);
	if (w != nullptr) {
		for (int i = 0; i < 6; i++) {
			if (w->IsWidgetLowered(WID_BS_ELECTRIC_NORM + i) || w->IsWidgetLowered(WID_BS_SEMAPHORE_NORM + i)) {
				vals[0] = i;
			}
		}
		vals[1] = w->IsWidgetLowered(WID_BS_CONVERT) ? 1 : 0;
	}
	jintArray arr = env->NewIntArray(3);
	if (arr != nullptr) env->SetIntArrayRegion(arr, 0, 3, vals);
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeClickSignalWidget(JNIEnv * /* env */, jobject /* thiz */, jint wid)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([wid]() {
		Window *w = FindWindowById(WindowClass::BuildSignal, 0);
		if (w != nullptr) {
			w->OnClick({0, 0}, wid, 1);
		}
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeCloseStationView(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_station_view_id = -1;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetStationInfo(JNIEnv *env, jobject /* thiz */, jint id)
{
	std::vector<std::string> fields(4, "");
	if (Station::IsValidID(static_cast<StationID>(id))) {
		const Station *st = Station::Get(static_cast<StationID>(id));
		fields[0] = st->GetCachedName();
		std::string waiting;
		for (const CargoSpec *cs : CargoSpec::Iterate()) {
			uint count = st->goods[cs->Index()].TotalCount();
			if (count > 0) {
				if (!waiting.empty()) waiting += ", ";
				waiting += fmt::format("{} {}", count, GetString(cs->name));
			}
		}
		fields[1] = waiting.empty() ? "No cargo waiting" : waiting;
		fields[2] = fmt::format("{}", st->xy.base());
		fields[3] = (st->owner == _local_company) ? "1" : "0";
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(4, str_cls, nullptr);
	for (size_t i = 0; i < 4; i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(fields[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeRenameStation(JNIEnv *env, jobject /* thiz */, jint id, jstring name)
{
	if (name == nullptr) return;
	const char *chars = env->GetStringUTFChars(name, nullptr);
	std::string sname = chars ? chars : "";
	if (chars != nullptr) env->ReleaseStringUTFChars(name, chars);
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([id, sname]() {
		if (Station::IsValidID(static_cast<StationID>(id))) {
			Command<Commands::RenameStation>::Post(STR_ERROR_CAN_T_RENAME_STATION, static_cast<StationID>(id), sname);
		}
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeCloseTownView(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_town_view_id = -1;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetTownInfo(JNIEnv *env, jobject /* thiz */, jint id)
{
	std::vector<std::string> fields(4, "");
	if (Town::IsValidID(static_cast<TownID>(id))) {
		const Town *t = Town::Get(static_cast<TownID>(id));
		fields[0] = t->GetCachedName();
		fields[1] = fmt::format("{}", t->cache.population);
		fields[2] = fmt::format("{}", t->cache.num_houses);
		fields[3] = fmt::format("{}", t->xy.base());
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(4, str_cls, nullptr);
	for (size_t i = 0; i < 4; i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(fields[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeTownAction(JNIEnv * /* env */, jobject /* thiz */, jint id, jint action)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([id, action]() {
		if (Town::IsValidID(static_cast<TownID>(id))) {
			const Town *t = Town::Get(static_cast<TownID>(id));
			Command<Commands::TownAction>::Post(STR_ERROR_CAN_T_DO_THIS, t->xy, static_cast<TownID>(id), static_cast<TownAction>(action));
		}
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeCloseIndustryView(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_industry_view_id = -1;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetIndustryInfo(JNIEnv *env, jobject /* thiz */, jint id)
{
	std::vector<std::string> fields(5, "");
	if (Industry::IsValidID(static_cast<IndustryID>(id))) {
		const Industry *ind = Industry::Get(static_cast<IndustryID>(id));
		fields[0] = ind->GetCachedName();
		std::string prod;
		for (const auto &p : ind->produced) {
			if (!IsValidCargoType(p.cargo)) continue;
			if (!prod.empty()) prod += " • ";
			const CargoSpec *cs = CargoSpec::Get(p.cargo);
			prod += fmt::format("{}: {}/mo", GetString(cs->name), p.history[LAST_MONTH].production);
		}
		fields[1] = prod.empty() ? "None" : prod;
		fields[2] = fmt::format("{}", ind->location.tile.base());
		std::string acc;
		for (const auto &a : ind->accepted) {
			if (!IsValidCargoType(a.cargo)) continue;
			if (!acc.empty()) acc += " • ";
			const CargoSpec *cs = CargoSpec::Get(a.cargo);
			acc += GetString(cs->name);
		}
		fields[3] = acc.empty() ? "None" : acc;
		fields[4] = fmt::format("{}", AndroidGetIndustryHighlightRole(static_cast<uint16_t>(id)));
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(5, str_cls, nullptr);
	for (size_t i = 0; i < 5; i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(fields[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeHighlightIndustryChain(JNIEnv * /* env */, jobject /* thiz */, jint industry_id)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) {
		RebuildIndustryHighlightOnMain(industry_id);
		return;
	}
	vd->QueueOnMainThread([industry_id]() {
		RebuildIndustryHighlightOnMain(industry_id);
	});
}

extern "C" JNIEXPORT jstring JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetHighlightChainLabel(JNIEnv *env, jobject /* thiz */)
{
	std::string label;
	{
		std::lock_guard<std::mutex> lock(g_ind_hl_mutex);
		label = g_highlight_chain_label;
	}
	return env->NewStringUTF(label.c_str());
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetIndustryChain(JNIEnv *env, jobject /* thiz */, jint id)
{
	std::vector<std::string> rows;
	if (Industry::IsValidID(static_cast<IndustryID>(id))) {
		const Industry *sel = Industry::Get(static_cast<IndustryID>(id));
		for (const Industry *other : Industry::Iterate()) {
			if (other->index == sel->index) continue;
			std::string match_recv;
			for (const auto &p : sel->produced) {
				if (!IsValidCargoType(p.cargo)) continue;
				if (other->IsCargoAccepted(p.cargo)) {
					if (!match_recv.empty()) match_recv += ", ";
					match_recv += GetString(CargoSpec::Get(p.cargo)->name);
				}
			}
			if (!match_recv.empty()) {
				rows.push_back(fmt::format("RECEIVER\t{}\t{}\t{}\t{}",
					other->index.base(), other->GetCachedName(), match_recv, other->location.tile.base()));
			}
			std::string match_prov;
			for (const auto &a : sel->accepted) {
				if (!IsValidCargoType(a.cargo)) continue;
				if (other->IsCargoProduced(a.cargo)) {
					if (!match_prov.empty()) match_prov += ", ";
					match_prov += GetString(CargoSpec::Get(a.cargo)->name);
				}
			}
			if (!match_prov.empty()) {
				rows.push_back(fmt::format("PROVIDER\t{}\t{}\t{}\t{}",
					other->index.base(), other->GetCachedName(), match_prov, other->location.tile.base()));
			}
		}
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeCloseDepot(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_depot_tile = -1;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetDepotVehicles(JNIEnv *env, jobject /* thiz */, jint tile, jint type)
{
	std::vector<std::string> rows;
	VehicleType vt = static_cast<VehicleType>(Clamp(type, 0, 3));
	TileIndex depot_tile(static_cast<uint32_t>(tile));
	for (const Vehicle *v : Vehicle::Iterate()) {
		if (v->owner != _local_company || v->type != vt || !v->IsPrimaryVehicle()) continue;
		if (tile >= 0 && (!v->IsInDepot() || v->tile != depot_tile)) continue;
		std::string vname = v->name.empty() ? fmt::format("#{}", v->unitnumber) : v->name;
		std::string status = v->vehstatus.Test(VehState::Stopped) ? "Stopped" : "Running";
		rows.push_back(fmt::format("{}\t{}\t{}\t{}", v->index.base(), vname, status,
			Engine::IsValidID(v->engine_type) ? static_cast<int>(v->engine_type.base()) : -1));
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetBuildableEngines(JNIEnv *env, jobject /* thiz */, jint type)
{
	std::vector<std::string> rows;
	VehicleType vt = static_cast<VehicleType>(Clamp(type, 0, 3));
	for (const Engine *e : Engine::IterateType(vt)) {
		if (!IsEngineBuildable(e->index, vt, _local_company)) continue;
		std::string name = e->name.empty() ? fmt::format("Engine #{}", e->index.base()) : e->name;
		Money cost = e->GetCost();
		uint speed = e->GetDisplayMaxSpeed();
		bool is_wagon = (vt == VehicleType::Train && e->GetPower() == 0);
		std::string info = GetEngineInfoString(e->index);
		std::string clean_info;
		clean_info.reserve(info.size());
		for (char ch : info) {
			if (ch == '\n') clean_info += " | ";
			else if (ch == '\t') clean_info += ' ';
			else if (ch != '\r') clean_info += ch;
		}
		rows.push_back(fmt::format("{}\t{}\t{}\t{}\t{}\t{}", e->index.base(), name, static_cast<int64_t>(cost), speed, is_wagon ? "1" : "0", clean_info));
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativePreloadEngineSprites(JNIEnv * /* env */, jobject /* thiz */, jint type)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	VehicleType vt = static_cast<VehicleType>(Clamp(type, 0, 3));
	vd->QueueOnMainThread([vt]() {
		CacheEngineSpritesForType(vt);
	});
}

extern "C" JNIEXPORT jintArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetEngineSprite(JNIEnv *env, jobject /* thiz */, jint engine_id)
{
	if (engine_id < 0) return nullptr;
	std::vector<jint> packed;
	{
		std::lock_guard<std::mutex> lock(g_sprite_cache_mutex);
		auto it = g_sprite_cache.find(static_cast<uint16_t>(engine_id));
		if (it != g_sprite_cache.end() && it->second.width > 0 && it->second.height > 0) {
			packed.reserve(2 + it->second.argb.size());
			packed.push_back(static_cast<jint>(it->second.width));
			packed.push_back(static_cast<jint>(it->second.height));
			packed.insert(packed.end(), it->second.argb.begin(), it->second.argb.end());
		}
	}
	if (packed.empty()) return nullptr;
	jintArray arr = env->NewIntArray(static_cast<jsize>(packed.size()));
	if (arr != nullptr) {
		env->SetIntArrayRegion(arr, 0, static_cast<jsize>(packed.size()), packed.data());
	}
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeBuyVehicle(JNIEnv * /* env */, jobject /* thiz */, jint tile, jint engine_id)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr || tile < 0) return;
	vd->QueueOnMainThread([tile, engine_id]() {
		TileIndex t(static_cast<uint32_t>(tile));
		EngineID eid(static_cast<uint16_t>(engine_id));
		Command<Commands::BuildVehicle>::Post(STR_ERROR_CAN_T_BUY_TRAIN, t, eid, true, INVALID_CARGO, ClientID{});
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeSellVehicle(JNIEnv * /* env */, jobject /* thiz */, jint veh_id)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([veh_id]() {
		if (Vehicle::IsValidID(static_cast<VehicleID>(veh_id))) {
			const Vehicle *v = Vehicle::Get(static_cast<VehicleID>(veh_id));
			Command<Commands::SellVehicle>::Post(STR_ERROR_CAN_T_SELL_TRAIN, v->tile, v->index, true, true, ClientID{});
		}
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeCloseVehicleView(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_vehicle_view_id = -1;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetVehicleDetails(JNIEnv *env, jobject /* thiz */, jint veh_id)
{
	std::vector<std::string> rows;
	if (Vehicle::IsValidID(static_cast<VehicleID>(veh_id))) {
		const Vehicle *v = Vehicle::Get(static_cast<VehicleID>(veh_id));
		std::string vname = v->name.empty() ? fmt::format("#{}", v->unitnumber) : v->name;
		std::string status = v->vehstatus.Test(VehState::Crashed) ? "Crashed"
			: (v->vehstatus.Test(VehState::Stopped) ? "Stopped" : "Running");
		std::string cargo_str;
		uint total_cap = 0;
		uint total_load = 0;
		for (const Vehicle *u = v; u != nullptr; u = u->Next()) {
			total_cap += u->cargo_cap;
			total_load += u->cargo.TotalCount();
		}
		cargo_str = fmt::format("{}/{} loaded", total_load, total_cap);
		int rel_pct = (v->reliability * 100) >> 16;
		int max_spd = v->GetDisplayMaxSpeed();
		std::string stats = fmt::format("Max {} • {}% Rel", max_spd, rel_pct);
		rows.push_back(fmt::format("{}\t{}\t{}\t{}\t{}\t{}\t{}\t{}\t{}",
			vname, status, static_cast<int64_t>(v->GetDisplayProfitThisYear()), v->tile.base(),
			static_cast<int>(v->type), v->IsInDepot() ? 1 : 0, cargo_str, stats,
			Engine::IsValidID(v->engine_type) ? static_cast<int>(v->engine_type.base()) : -1));
		int idx = 0;
		for (const Order &o : v->Orders()) {
			std::string desc = "Order";
			if (o.IsType(OT_GOTO_STATION) && Station::IsValidID(o.GetDestination().ToStationID())) {
				desc = fmt::format("Go to {}", Station::Get(o.GetDestination().ToStationID())->GetCachedName());
			} else if (o.IsType(OT_GOTO_DEPOT)) {
				desc = "Go to Depot";
			} else if (o.IsType(OT_GOTO_WAYPOINT)) {
				desc = "Go to Waypoint";
			}
			int load_t = static_cast<int>(o.GetLoadType());
			int unload_t = static_cast<int>(o.GetUnloadType());
			int non_stop = static_cast<int>(o.GetNonStopType().base());
			rows.push_back(fmt::format("{}\t{}\t{}\t{}\t{}", idx, desc, load_t, unload_t, non_stop));
			idx++;
		}
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeVehicleAction(JNIEnv * /* env */, jobject /* thiz */, jint veh_id, jint action)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([veh_id, action]() {
		if (!Vehicle::IsValidID(static_cast<VehicleID>(veh_id))) return;
		const Vehicle *v = Vehicle::Get(static_cast<VehicleID>(veh_id));
		if (action == 0) {
			Command<Commands::StartStopVehicle>::Post(STR_NULL, v->tile, v->index, true);
		} else if (action == 1) {
			Command<Commands::SendVehicleToDepot>::Post(STR_NULL, v->index, DepotCommandFlag{}, VehicleListIdentifier{});
		} else if (action == 2) {
			TileIndex depot_t = v->tile;
			if (!v->IsInDepot()) {
				TransportType tt = static_cast<TransportType>(v->type);
				for (const Depot *d : Depot::Iterate()) {
					if (GetTileOwner(d->xy) == v->owner && IsDepotTypeTile(d->xy, tt)) {
						depot_t = d->xy;
						break;
					}
				}
			}
			Command<Commands::CloneVehicle>::Post(STR_ERROR_CAN_T_BUY_TRAIN, depot_t, v->index, false);
		} else if (action == 3) {
			if (v->type == VehicleType::Train) {
				Command<Commands::ReverseTrainDirection>::Post(STR_ERROR_CAN_T_REVERSE_DIRECTION_RAIL_VEHICLE, v->tile, v->index, false);
			} else if (v->type == VehicleType::Road) {
				Command<Commands::TurnRoadVehicle>::Post(STR_ERROR_CAN_T_MAKE_ROAD_VEHICLE_TURN, v->tile, v->index);
			}
		}
	});
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetPlayerStations(JNIEnv *env, jobject /* thiz */)
{
	std::vector<std::string> rows;
	for (const Station *st : Station::Iterate()) {
		if (st->owner != _local_company) continue;
		rows.push_back(fmt::format("{}\t{}", st->index.base(), st->GetCachedName()));
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeAddVehicleOrder(JNIEnv * /* env */, jobject /* thiz */, jint veh_id, jint station_id)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([veh_id, station_id]() {
		if (!Vehicle::IsValidID(static_cast<VehicleID>(veh_id))) return;
		const Vehicle *v = Vehicle::Get(static_cast<VehicleID>(veh_id));
		Order order;
		order.MakeGoToStation(static_cast<StationID>(station_id));
		Command<Commands::InsertOrder>::Post(STR_ERROR_CAN_T_INSERT_NEW_ORDER, v->tile, v->index, v->GetNumOrders(), order);
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeDeleteVehicleOrder(JNIEnv * /* env */, jobject /* thiz */, jint veh_id, jint order_idx)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([veh_id, order_idx]() {
		if (!Vehicle::IsValidID(static_cast<VehicleID>(veh_id))) return;
		const Vehicle *v = Vehicle::Get(static_cast<VehicleID>(veh_id));
		Command<Commands::DeleteOrder>::Post(STR_ERROR_CAN_T_DELETE_THIS_ORDER, v->tile, v->index, static_cast<VehicleOrderID>(order_idx));
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeCloseBridgePicker(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_bridge_active = false;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetAvailableBridges(JNIEnv *env, jobject /* thiz */)
{
	std::vector<std::string> rows;
	TileIndex s(static_cast<uint32_t>(g_bridge_start));
	TileIndex e(static_cast<uint32_t>(g_bridge_end));
	uint len = DistanceManhattan(s, e) > 1 ? DistanceManhattan(s, e) - 1 : 0;
	for (BridgeType bt = 0; bt < MAX_BRIDGES; bt++) {
		if (!CheckBridgeAvailability(bt, len).Succeeded()) continue;
		const BridgeSpec *b = GetBridgeSpec(bt);
		CommandCost cc = Command<Commands::BuildBridge>::Do(DoCommandFlag::Auto, e, s,
			static_cast<TransportType>(g_bridge_transport), bt,
			static_cast<RailType>(g_bridge_railtype), static_cast<RoadType>(g_bridge_roadtype));
		if (cc.Failed()) continue;
		rows.push_back(fmt::format("{}\t{}\t{}\t{}", bt, GetString(b->material), b->speed, static_cast<int64_t>(cc.GetCost())));
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeBuildBridge(JNIEnv * /* env */, jobject /* thiz */, jint bridge_type)
{
	int s_i, e_i, tr, rt, rdt;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		s_i = g_bridge_start;
		e_i = g_bridge_end;
		tr = g_bridge_transport;
		rt = g_bridge_railtype;
		rdt = g_bridge_roadtype;
		g_bridge_active = false;
	}
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([s_i, e_i, tr, rt, rdt, bridge_type]() {
		Command<Commands::BuildBridge>::Post(STR_ERROR_CAN_T_BUILD_BRIDGE_HERE,
			TileIndex(static_cast<uint32_t>(e_i)), TileIndex(static_cast<uint32_t>(s_i)),
			static_cast<TransportType>(tr), static_cast<BridgeType>(bridge_type),
			static_cast<RailType>(rt), static_cast<RoadType>(rdt));
	});
}

extern "C" JNIEXPORT jintArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetRoadStationState(JNIEnv *env, jobject /* thiz */)
{
	jint vals[2] = {0, 0};
	Window *w = FindRoadStationWindow();
	if (w != nullptr) {
		for (int i = 0; i < 6; i++) {
			if (w->IsWidgetLowered(WID_BROS_STATION_NE + i)) vals[0] = i;
		}
		vals[1] = _settings_client.gui.station_show_coverage ? 1 : 0;
	}
	jintArray arr = env->NewIntArray(2);
	if (arr != nullptr) env->SetIntArrayRegion(arr, 0, 2, vals);
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeClickRoadStationWidget(JNIEnv * /* env */, jobject /* thiz */, jint wid)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([wid]() {
		Window *w = FindRoadStationWindow();
		if (w != nullptr) {
			w->OnClick({0, 0}, wid, 1);
			UpdateTileSelection();
			AndroidRefreshPreviewEstimate();
		}
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeClickDepotDir(JNIEnv * /* env */, jobject /* thiz */, jint mode, jint dir)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([mode, dir]() {
		if (mode == 1) {
			if (Window *w = FindWindowById(WindowClass::BuildDepot, TransportType::Rail); w != nullptr) {
				w->OnClick({0, 0}, WID_BRAD_DEPOT_NE + Clamp(dir, 0, 3), 1);
			}
		} else if (mode == 2) {
			if (Window *w = FindWindowById(WindowClass::BuildDepot, TransportType::Road); w != nullptr) {
				w->OnClick({0, 0}, WID_BROD_DEPOT_NE + Clamp(dir, 0, 3), 1);
			}
		} else if (mode == 3) {
			if (Window *w = FindWindowById(WindowClass::BuildDepot, TransportType::Water); w != nullptr) {
				w->OnClick({0, 0}, dir == 0 ? WID_BDD_X : WID_BDD_Y, 1);
			}
		}
		UpdateTileSelection();
		AndroidRefreshPreviewEstimate();
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeCloseLandInfo(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_land_info_tile = -1;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetLandInfo(JNIEnv *env, jobject /* thiz */, jint tile)
{
	std::vector<std::string> fields(3, "");
	if (tile >= 0 && IsValidTile(static_cast<uint32_t>(tile))) {
		TileIndex t(static_cast<uint32_t>(tile));
		fields[0] = fmt::format("Tile ({}, {}) • Height {}", TileX(t), TileY(t), TileHeight(t));
		const Town *town = ClosestTownFromTile(t, UINT_MAX);
		fields[1] = town != nullptr ? fmt::format("Near {}", town->GetCachedName()) : "Wilderness";
		Owner owner = GetTileOwner(t);
		fields[2] = Company::IsValidID(owner) ? fmt::format("Owned by Company #{}", owner.base() + 1) : "Public / Unowned";
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(3, str_cls, nullptr);
	for (size_t i = 0; i < 3; i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(fields[i].c_str()));
	return arr;
}

std::vector<std::string> AndroidGetAirportList(int *out_layout, int *out_coverage);
void AndroidSelectAirport(int cls_idx, int spec_idx, int layout_step, int coverage);

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetAirports(JNIEnv *env, jobject /* thiz */)
{
	int layout = 0, cov = 0;
	std::vector<std::string> rows = AndroidGetAirportList(&layout, &cov);
	rows.push_back(fmt::format("META\t{}\t{}", layout, cov));
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeSelectAirport(JNIEnv * /* env */, jobject /* thiz */, jint cls_idx, jint spec_idx, jint layout_step, jint coverage)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([cls_idx, spec_idx, layout_step, coverage]() {
		AndroidSelectAirport(cls_idx, spec_idx, layout_step, coverage);
		UpdateTileSelection();
		AndroidRefreshPreviewEstimate();
	});
}

extern "C" JNIEXPORT jstring JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetNewsText(JNIEnv *env, jobject /* thiz */)
{
	std::string txt;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		txt = g_news_text;
	}
	return env->NewStringUTF(txt.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeDismissNews(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_news_active = false;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeUndoLastAction(JNIEnv * /* env */, jobject /* thiz */)
{
	UndoEntry entry{};
	bool has = false;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		if (!g_undo_stack.empty()) {
			entry = g_undo_stack.back();
			g_undo_stack.pop_back();
			has = true;
		}
	}
	if (!has) return;
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([entry]() {
		TileIndex s(entry.start_tile), e(entry.end_tile);
		if (entry.type == 0) {
			Command<Commands::RemoveRailLong>::Post(STR_NULL, e, s, static_cast<Track>(entry.track_or_dir));
		} else if (entry.type == 1) {
			Command<Commands::RemoveRail>::Post(STR_NULL, s, static_cast<Track>(entry.track_or_dir));
		} else if (entry.type == 2) {
			Command<Commands::RemoveRoadLong>::Post(STR_NULL, e, s, static_cast<RoadType>(entry.roadtype), static_cast<Axis>(entry.track_or_dir), entry.start_half, entry.end_half);
		}
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeStartCompassPick(JNIEnv * /* env */, jobject /* thiz */, jint pick_mode)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_compass_pick_mode = pick_mode;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeSetCompassTile(JNIEnv * /* env */, jobject /* thiz */, jint slot, jint tile)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	if (slot <= 1) {
		g_compass_a_tile = tile;
		g_compass_a_label = DescribeCompassTile(tile);
	} else {
		g_compass_b_tile = tile;
		g_compass_b_label = DescribeCompassTile(tile);
	}
	g_compass_pick_mode = 0;
	if (g_compass_a_tile >= 0 && g_compass_b_tile >= 0) {
		g_compass_head_tile = g_compass_swapped ? g_compass_b_tile : g_compass_a_tile;
		g_compass_target_tile = g_compass_swapped ? g_compass_a_tile : g_compass_b_tile;
		g_compass_dir = ComputeIsoCardinalDir(g_compass_head_tile, g_compass_target_tile);
	}
	g_compass_active = (g_compass_a_tile >= 0 || g_compass_b_tile >= 0);
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeSwapCompass(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_compass_swapped = !g_compass_swapped;
	if (g_compass_a_tile >= 0 && g_compass_b_tile >= 0) {
		g_compass_head_tile = g_compass_swapped ? g_compass_b_tile : g_compass_a_tile;
		g_compass_target_tile = g_compass_swapped ? g_compass_a_tile : g_compass_b_tile;
		g_compass_dir = ComputeIsoCardinalDir(g_compass_head_tile, g_compass_target_tile);
	}
	g_compass_active = (g_compass_a_tile >= 0 || g_compass_b_tile >= 0);
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeClearCompass(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_compass_pick_mode = 0;
	g_compass_active = false;
	g_compass_swapped = false;
	g_compass_a_tile = -1;
	g_compass_b_tile = -1;
	g_compass_head_tile = -1;
	g_compass_target_tile = -1;
	g_compass_a_label.clear();
	g_compass_b_label.clear();
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetCompassInfo(JNIEnv *env, jobject /* thiz */)
{
	std::string a_lbl, b_lbl, head_lbl, target_lbl;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		a_lbl = g_compass_a_label.empty() ? "Tap to pick Start" : g_compass_a_label;
		b_lbl = g_compass_b_label.empty() ? "Tap to pick Target" : g_compass_b_label;
		head_lbl = g_compass_swapped ? b_lbl : a_lbl;
		target_lbl = g_compass_swapped ? a_lbl : b_lbl;
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(4, str_cls, nullptr);
	env->SetObjectArrayElement(arr, 0, env->NewStringUTF(a_lbl.c_str()));
	env->SetObjectArrayElement(arr, 1, env->NewStringUTF(b_lbl.c_str()));
	env->SetObjectArrayElement(arr, 2, env->NewStringUTF(head_lbl.c_str()));
	env->SetObjectArrayElement(arr, 3, env->NewStringUTF(target_lbl.c_str()));
	return arr;
}

/* ==================== Phase 2 Preview, Minimap & Vehicle Extensions ==================== */

extern "C" JNIEXPORT jstring JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetPreviewLabel(JNIEnv *env, jobject /* thiz */)
{
	std::string lbl;
	{
		std::lock_guard<std::mutex> lock(g_hud_mutex);
		lbl = g_preview_label;
	}
	return env->NewStringUTF(lbl.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeConfirmPreview(JNIEnv * /* env */, jobject /* thiz */)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([]() {
		if (_thd.place_mode == HT_NONE || g_preview_mode == 0) return;
		if (g_preview_mode == 1) {
			AndroidInvokePlaceObject();
			/* Single-tap stamps whose OnPlaceObject starts Sizing (e.g. Road/Tram Stops) commit immediately */
			if (_special_mouse_mode == SpecialMouseMode::Sizing) {
				AndroidCommitSizingPreview();
			}
		} else if (_special_mouse_mode == SpecialMouseMode::Sizing) {
			AndroidCommitSizingPreview();
		}
		{
			std::lock_guard<std::mutex> lock(g_hud_mutex);
			g_preview_mode = 0;
			g_preview_tile_a = -1;
			g_preview_tile_b = -1;
			g_preview_cost = -1;
			g_preview_label.clear();
		}
		UpdateTileSelection();
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeRotatePreview(JNIEnv * /* env */, jobject /* thiz */)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([]() {
		if (Window *cb = _thd.GetCallbackWnd(); cb != nullptr) {
			cb->AndroidRotatePreview();
			UpdateTileSelection();
			AndroidRefreshPreviewEstimate();
		}
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeClearPreview(JNIEnv * /* env */, jobject /* thiz */)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([]() {
		if (_special_mouse_mode == SpecialMouseMode::Sizing) {
			_special_mouse_mode = SpecialMouseMode::None;
			HighLightStyle others = _thd.place_mode & ~(HT_DRAG_MASK | HT_DIR_MASK);
			if ((_thd.next_drawstyle & HT_DRAG_MASK) == HT_RECT) _thd.place_mode = HT_RECT | others;
			else if (_thd.select_method & VPM_SIGNALDIRS) _thd.place_mode = HT_RECT | others;
			else if (_thd.select_method & VPM_RAILDIRS) _thd.place_mode = (_thd.select_method & ~VPM_RAILDIRS) ? _thd.next_drawstyle : (HT_RAIL | others);
			else _thd.place_mode = HT_POINT | others;
			SetTileSelectSize(1, 1);
		}
		{
			std::lock_guard<std::mutex> lock(g_hud_mutex);
			g_preview_mode = 0;
			g_preview_tile_a = -1;
			g_preview_tile_b = -1;
			g_preview_cost = -1;
			g_preview_label.clear();
		}
		UpdateTileSelection();
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeSetTouchPaintDragMode(JNIEnv * /* env */, jobject /* thiz */, jboolean enabled)
{
	g_touch_paint_drag_mode = (enabled == JNI_TRUE);
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd != nullptr) {
		vd->QueueOnMainThread([]() {
			if (g_touch_paint_drag_mode && _special_mouse_mode == SpecialMouseMode::Sizing) {
				_special_mouse_mode = SpecialMouseMode::None;
			}
			{
				std::lock_guard<std::mutex> lock(g_hud_mutex);
				g_preview_mode = 0;
				g_preview_tile_a = -1;
				g_preview_tile_b = -1;
				g_preview_cost = -1;
				g_preview_label.clear();
			}
			UpdateTileSelection();
		});
	}
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeCloseSmallMap(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_smallmap_open = false;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeClearHudSheetRequest(JNIEnv * /* env */, jobject /* thiz */)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_hud_sheet_request = 0;
}

extern "C" JNIEXPORT jintArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetMinimapPixels(JNIEnv *env, jobject /* thiz */, jint target_w, jint target_h, jint layer)
{
	int w = Clamp(static_cast<int>(target_w), 32, 320);
	int h = Clamp(static_cast<int>(target_h), 32, 320);
	std::vector<jint> out(static_cast<size_t>(w * h + 4), 0);

	uint mx = Map::SizeX();
	uint my = Map::SizeY();
	int active_hl = g_highlight_industry_id.load(std::memory_order_acquire);
	std::vector<IndustryHighlightMarker> hl_markers;
	if (active_hl >= 0) {
		std::lock_guard<std::mutex> lock(g_ind_hl_mutex);
		hl_markers = g_highlight_markers;
	}
	if (mx > 0 && my > 0) {
		for (int py = 0; py < h; py++) {
			uint ty = static_cast<uint>((static_cast<uint64_t>(py) * my) / h);
			if (ty >= my) ty = my - 1;
			for (int px = 0; px < w; px++) {
				uint tx = static_cast<uint>((static_cast<uint64_t>(px) * mx) / w);
				if (tx >= mx) tx = mx - 1;
				TileIndex t = TileXY(tx, ty);
				TileType tt = GetTileType(t);
				uint th = TileHeight(t);
				uint32_t col = 0xFF1F4E2B; // emerald grass base
				switch (tt) {
					case TileType::Void: col = 0xFF0A0F1A; break;
					case TileType::Water: col = (active_hl >= 0) ? 0xFF172554 : 0xFF1D4ED8; break;
					case TileType::Station: col = 0xFF38BDF8; break;
					case TileType::Railway: col = 0xFFF1F5F9; break;
					case TileType::Road: col = (layer == 2) ? 0xFF94A3B8 : 0xFF475569; break;
					case TileType::House: col = (active_hl >= 0) ? 0xFF92400E : 0xFFF59E0B; break;
					case TileType::Industry: {
						if (active_hl >= 0) {
							int role = AndroidGetIndustryHighlightRole(GetIndustryIndex(t).base());
							col = (role == 1) ? 0xFFF97316u : ((role == 2) ? 0xFF06B6D4u : 0xFF475569u);
						} else {
							col = 0xFFEF4444u;
						}
						break;
					}
					case TileType::Trees: col = (active_hl >= 0) ? 0xFF0B2E18 : 0xFF14532D; break;
					case TileType::TunnelBridge: col = 0xFFCBD5E1; break;
					default: {
						/* Height-shaded terrain */
						int r = Clamp(24 + static_cast<int>(th) * 6, 16, 130);
						int g = Clamp(88 + static_cast<int>(th) * 7, 60, 175);
						int b = Clamp(46 + static_cast<int>(th) * 4, 30, 110);
						if (layer == 1 || active_hl >= 0) { // Industries / Chain emphasis: dim land
							r /= 2; g /= 2; b /= 2;
						}
						col = 0xFF000000u | (static_cast<uint32_t>(r) << 16) | (static_cast<uint32_t>(g) << 8) | static_cast<uint32_t>(b);
						break;
					}
				}
				out[static_cast<size_t>(py * w + px)] = static_cast<jint>(col);
			}
		}

		/* Stamp high-visibility 3x3 radar blips for highlighted Provider (Orange) & Receiver (Cyan) industries */
		for (const auto &m : hl_markers) {
			int px_c = Clamp(static_cast<int>((static_cast<uint64_t>(m.tx) * w) / mx), 0, w - 1);
			int py_c = Clamp(static_cast<int>((static_cast<uint64_t>(m.ty) * h) / my), 0, h - 1);
			uint32_t ring = (m.role == 1) ? 0xFFF97316u : 0xFF06B6D4u;
			uint32_t core = (m.id == static_cast<uint16_t>(active_hl)) ? 0xFFFFFFFFu
				: ((m.role == 1) ? 0xFFFFEDD5u : 0xFFCFFAFEu);
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int x = px_c + dx;
					int y = py_c + dy;
					if (x < 0 || x >= w || y < 0 || y >= h) continue;
					out[static_cast<size_t>(y * w + x)] = static_cast<jint>((dx == 0 && dy == 0) ? core : ring);
				}
			}
		}

		if (const Window *mw = GetMainWindow(); mw != nullptr && mw->viewport != nullptr) {
			Point tl = TranslateXYToTileCoord(*mw->viewport, mw->viewport->left, mw->viewport->top, true);
			Point br = TranslateXYToTileCoord(*mw->viewport, mw->viewport->left + mw->viewport->width, mw->viewport->top + mw->viewport->height, true);
			int cx0 = Clamp(tl.x / static_cast<int>(TILE_SIZE), 0, static_cast<int>(mx - 1));
			int cy0 = Clamp(tl.y / static_cast<int>(TILE_SIZE), 0, static_cast<int>(my - 1));
			int cx1 = Clamp(br.x / static_cast<int>(TILE_SIZE), 0, static_cast<int>(mx - 1));
			int cy1 = Clamp(br.y / static_cast<int>(TILE_SIZE), 0, static_cast<int>(my - 1));
			if (cx0 > cx1) std::swap(cx0, cx1);
			if (cy0 > cy1) std::swap(cy0, cy1);
			out[static_cast<size_t>(w * h + 0)] = static_cast<jint>((cx0 * 1000) / mx);
			out[static_cast<size_t>(w * h + 1)] = static_cast<jint>((cy0 * 1000) / my);
			out[static_cast<size_t>(w * h + 2)] = static_cast<jint>((cx1 * 1000) / mx);
			out[static_cast<size_t>(w * h + 3)] = static_cast<jint>((cy1 * 1000) / my);
		}
	}

	jintArray arr = env->NewIntArray(static_cast<jsize>(out.size()));
	if (arr != nullptr) env->SetIntArrayRegion(arr, 0, static_cast<jsize>(out.size()), out.data());
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeJumpToMapFrac(JNIEnv * /* env */, jobject /* thiz */, jfloat nx, jfloat ny)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([nx, ny]() {
		uint mx = Map::SizeX();
		uint my = Map::SizeY();
		if (mx == 0 || my == 0) return;
		uint tx = static_cast<uint>(Clamp(static_cast<int>(nx * mx), 1, static_cast<int>(mx - 2)));
		uint ty = static_cast<uint>(Clamp(static_cast<int>(ny * my), 1, static_cast<int>(my - 2)));
		ScrollMainWindowToTile(TileXY(tx, ty), true);
	});
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeStartOrderMapPick(JNIEnv * /* env */, jobject /* thiz */, jint veh_id)
{
	std::lock_guard<std::mutex> lock(g_hud_mutex);
	g_order_pick_vehicle_id = veh_id;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeModifyVehicleOrder(JNIEnv * /* env */, jobject /* thiz */, jint veh_id, jint order_idx, jint field, jint val)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([veh_id, order_idx, field, val]() {
		if (!Vehicle::IsValidID(static_cast<VehicleID>(veh_id))) return;
		const Vehicle *v = Vehicle::Get(static_cast<VehicleID>(veh_id));
		if (field == 0) {
			Command<Commands::ModifyOrder>::Post(STR_ERROR_CAN_T_MODIFY_THIS_ORDER, v->tile, v->index, static_cast<VehicleOrderID>(order_idx), MOF_LOAD, val);
		} else if (field == 1) {
			Command<Commands::ModifyOrder>::Post(STR_ERROR_CAN_T_MODIFY_THIS_ORDER, v->tile, v->index, static_cast<VehicleOrderID>(order_idx), MOF_UNLOAD, val);
		} else if (field == 2) {
			Command<Commands::ModifyOrder>::Post(STR_ERROR_CAN_T_MODIFY_THIS_ORDER, v->tile, v->index, static_cast<VehicleOrderID>(order_idx), MOF_NON_STOP, val);
		}
	});
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_openttd_openttd_MainActivity_nativeGetVehicleRefitOptions(JNIEnv *env, jobject /* thiz */, jint veh_id)
{
	std::vector<std::string> rows;
	if (Vehicle::IsValidID(static_cast<VehicleID>(veh_id))) {
		const Vehicle *v = Vehicle::Get(static_cast<VehicleID>(veh_id));
		for (const CargoSpec *cs : CargoSpec::Iterate()) {
			auto [cost, cap, mail_cap, caps] = Command<Commands::RefitVehicle>::Do(DoCommandFlag::QueryCost, v->index, cs->Index(), 0, false, false, 0);
			if (cost.Failed() || (cap == 0 && mail_cap == 0)) continue;
			rows.push_back(fmt::format("{}\t0\t{}\t{}\t{}", cs->Index(), GetString(cs->name), static_cast<int64_t>(cost.GetCost()), cap));
		}
	}
	jclass str_cls = env->FindClass("java/lang/String");
	jobjectArray arr = env->NewObjectArray(static_cast<jsize>(rows.size()), str_cls, nullptr);
	for (size_t i = 0; i < rows.size(); i++) env->SetObjectArrayElement(arr, static_cast<jsize>(i), env->NewStringUTF(rows[i].c_str()));
	return arr;
}

extern "C" JNIEXPORT void JNICALL
Java_org_openttd_openttd_MainActivity_nativeRefitVehicle(JNIEnv * /* env */, jobject /* thiz */, jint veh_id, jint cargo, jint subtype)
{
	VideoDriver *vd = VideoDriver::GetInstance();
	if (vd == nullptr) return;
	vd->QueueOnMainThread([veh_id, cargo, subtype]() {
		if (!Vehicle::IsValidID(static_cast<VehicleID>(veh_id))) return;
		const Vehicle *v = Vehicle::Get(static_cast<VehicleID>(veh_id));
		Command<Commands::RefitVehicle>::Post(GetCmdRefitVehMsg(v), v->tile, v->index, static_cast<CargoType>(cargo), static_cast<uint8_t>(subtype), false, false, 0);
	});
}
