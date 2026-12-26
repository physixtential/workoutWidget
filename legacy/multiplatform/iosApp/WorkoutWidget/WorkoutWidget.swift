import WidgetKit
import SwiftUI

struct WorkoutEntry: TimelineEntry {
    let date: Date
    let workouts: [WorkoutData]
}

struct WorkoutData: Identifiable {
    let id = UUID()
    let type: String
    let lastDone: String
}

struct WorkoutProvider: TimelineProvider {
    func placeholder(in context: Context) -> WorkoutEntry {
        WorkoutEntry(date: Date(), workouts: [
            WorkoutData(type: "Chest", lastDone: "2h"),
            WorkoutData(type: "Back", lastDone: "1d"),
            WorkoutData(type: "Legs", lastDone: "—"),
            WorkoutData(type: "Arms", lastDone: "5h"),
            WorkoutData(type: "Shoulders", lastDone: "3d"),
            WorkoutData(type: "Cardio", lastDone: "30m")
        ])
    }

    func getSnapshot(in context: Context, completion: @escaping (WorkoutEntry) -> Void) {
        let entry = WorkoutEntry(date: Date(), workouts: placeholder(in: context).workouts)
        completion(entry)
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<WorkoutEntry>) -> Void) {
        let entry = WorkoutEntry(date: Date(), workouts: placeholder(in: context).workouts)
        let nextUpdate = Calendar.current.date(byAdding: .minute, value: 30, to: Date())!
        let timeline = Timeline(entries: [entry], policy: .after(nextUpdate))
        completion(timeline)
    }
}

struct WorkoutWidgetEntryView: View {
    var entry: WorkoutProvider.Entry
    @Environment(\.widgetFamily) var family

    var body: some View {
        VStack(spacing: 4) {
            HStack {
                Text("WORKOUT")
                    .font(.system(size: 9, weight: .bold))
                    .foregroundColor(.secondary)
                Spacer()
                Image(systemName: "arrow.up.right")
                    .font(.system(size: 8))
                    .foregroundColor(.secondary)
            }
            .padding(.horizontal, 8)
            .padding(.top, 6)
            
            HStack(spacing: 4) {
                ForEach(entry.workouts.prefix(3)) { workout in
                    WorkoutCellView(workout: workout)
                }
            }
            .padding(.horizontal, 4)
            
            HStack(spacing: 4) {
                ForEach(entry.workouts.drop(3).prefix(3)) { workout in
                    WorkoutCellView(workout: workout)
                }
            }
            .padding(.horizontal, 4)
            .padding(.bottom, 4)
        }
        .containerBackground(for: .widget) {
            Color(red: 0.1, green: 0.1, blue: 0.1)
        }
    }
}

struct WorkoutCellView: View {
    let workout: WorkoutData
    
    var body: some View {
        VStack(spacing: 2) {
            Text(workout.lastDone)
                .font(.system(size: 16, weight: .medium))
                .foregroundColor(Color(red: 0.31, green: 0.76, blue: 0.96))
            Text(workout.type.uppercased())
                .font(.system(size: 7, weight: .medium))
                .foregroundColor(.primary.opacity(0.7))
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(white: 0.15))
        .cornerRadius(8)
        .onTapGesture {
            logWorkout(workout.type)
        }
    }
    
    private func logWorkout(_ type: String) {
        // This will be connected to shared Kotlin code via WidgetKit
    }
}

@main
struct WorkoutWidget: Widget {
    let kind: String = "WorkoutWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: WorkoutProvider()) { entry in
            WorkoutWidgetEntryView(entry: entry)
        }
        .configurationDisplayName("Workout Tracker")
        .description("Track your workout schedule.")
        .supportedFamilies([.systemMedium])
    }
}

#Preview(as: .systemMedium) {
    WorkoutWidget()
} timeline: {
    WorkoutEntry(date: .now, workouts: [
        WorkoutData(type: "Chest", lastDone: "2h"),
        WorkoutData(type: "Back", lastDone: "1d"),
        WorkoutData(type: "Legs", lastDone: "—"),
        WorkoutData(type: "Arms", lastDone: "5h"),
        WorkoutData(type: "Shoulders", lastDone: "3d"),
        WorkoutData(type: "Cardio", lastDone: "30m")
    ])
}
