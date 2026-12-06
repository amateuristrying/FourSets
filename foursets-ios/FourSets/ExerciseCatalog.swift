import Foundation

struct Exercise: Identifiable, Hashable {
    let id: String
    let name: String
    let equipment: String
    let muscles: [MuscleRegion]
    var timed = false

    static let catalog: [Exercise] = [
        .init(id: "bench-press", name: "Barbell bench press", equipment: "Barbell", muscles: [.chest, .triceps, .shoulders]),
        .init(id: "dumbbell-bench", name: "Dumbbell bench press", equipment: "Dumbbells", muscles: [.chest, .triceps]),
        .init(id: "incline-press", name: "Incline dumbbell press", equipment: "Dumbbells", muscles: [.chest, .shoulders]),
        .init(id: "cable-fly", name: "Cable chest fly", equipment: "Cable", muscles: [.chest]),
        .init(id: "push-up", name: "Push-up", equipment: "Bodyweight", muscles: [.chest, .triceps]),
        .init(id: "pull-up", name: "Pull-up", equipment: "Pull-up bar", muscles: [.back, .biceps]),
        .init(id: "lat-pulldown", name: "Lat pulldown", equipment: "Cable", muscles: [.back, .biceps]),
        .init(id: "seated-row", name: "Seated cable row", equipment: "Cable", muscles: [.back, .biceps]),
        .init(id: "dumbbell-row", name: "Single-arm dumbbell row", equipment: "Dumbbell", muscles: [.back, .biceps]),
        .init(id: "overhead-press", name: "Overhead press", equipment: "Barbell", muscles: [.shoulders, .triceps]),
        .init(id: "lateral-raise", name: "Lateral raise", equipment: "Dumbbells", muscles: [.shoulders]),
        .init(id: "rear-delt-fly", name: "Rear delt fly", equipment: "Dumbbells", muscles: [.shoulders, .back]),
        .init(id: "face-pull", name: "Face pull", equipment: "Cable", muscles: [.shoulders, .traps]),
        .init(id: "dumbbell-shrug", name: "Dumbbell shrug", equipment: "Dumbbells", muscles: [.traps]),
        .init(id: "barbell-shrug", name: "Barbell shrug", equipment: "Barbell", muscles: [.traps]),
        .init(id: "farmer-hold", name: "Farmer hold", equipment: "Dumbbells", muscles: [.traps, .forearms], timed: true),
        .init(id: "barbell-curl", name: "Barbell curl", equipment: "Barbell", muscles: [.biceps]),
        .init(id: "dumbbell-curl", name: "Dumbbell curl", equipment: "Dumbbells", muscles: [.biceps]),
        .init(id: "hammer-curl", name: "Hammer curl", equipment: "Dumbbells", muscles: [.biceps, .forearms]),
        .init(id: "preacher-curl", name: "Preacher curl", equipment: "EZ bar", muscles: [.biceps]),
        .init(id: "triceps-pushdown", name: "Triceps pushdown", equipment: "Cable", muscles: [.triceps]),
        .init(id: "overhead-extension", name: "Overhead triceps extension", equipment: "Dumbbell", muscles: [.triceps]),
        .init(id: "skull-crusher", name: "Skull crusher", equipment: "EZ bar", muscles: [.triceps]),
        .init(id: "wrist-curl", name: "Wrist curl", equipment: "Dumbbells", muscles: [.forearms]),
        .init(id: "reverse-wrist-curl", name: "Reverse wrist curl", equipment: "Dumbbells", muscles: [.forearms]),
        .init(id: "reverse-curl", name: "Reverse curl", equipment: "EZ bar", muscles: [.forearms, .biceps]),
        .init(id: "back-squat", name: "Back squat", equipment: "Barbell", muscles: [.quads, .glutes]),
        .init(id: "goblet-squat", name: "Goblet squat", equipment: "Dumbbell", muscles: [.quads, .glutes]),
        .init(id: "leg-press", name: "Leg press", equipment: "Machine", muscles: [.quads, .glutes]),
        .init(id: "leg-extension", name: "Leg extension", equipment: "Machine", muscles: [.quads]),
        .init(id: "split-squat", name: "Bulgarian split squat", equipment: "Dumbbells", muscles: [.quads, .glutes]),
        .init(id: "hip-thrust", name: "Hip thrust", equipment: "Barbell", muscles: [.glutes]),
        .init(id: "glute-bridge", name: "Glute bridge", equipment: "Bodyweight", muscles: [.glutes]),
        .init(id: "cable-kickback", name: "Cable glute kickback", equipment: "Cable", muscles: [.glutes]),
        .init(id: "romanian-deadlift", name: "Romanian deadlift", equipment: "Barbell", muscles: [.hams, .glutes]),
        .init(id: "seated-leg-curl", name: "Seated leg curl", equipment: "Machine", muscles: [.hams]),
        .init(id: "lying-leg-curl", name: "Lying leg curl", equipment: "Machine", muscles: [.hams]),
        .init(id: "nordic-curl", name: "Nordic curl", equipment: "Bodyweight", muscles: [.hams]),
        .init(id: "cable-crunch", name: "Cable crunch", equipment: "Cable", muscles: [.abs]),
        .init(id: "hanging-knee-raise", name: "Hanging knee raise", equipment: "Pull-up bar", muscles: [.abs]),
        .init(id: "dead-bug", name: "Dead bug", equipment: "Bodyweight", muscles: [.abs]),
        .init(id: "plank", name: "Plank", equipment: "Bodyweight", muscles: [.abs], timed: true)
    ]

    static func search(_ query: String, muscle: MuscleRegion) -> [Exercise] {
        let terms = query.split(whereSeparator: \.isWhitespace).map(String.init)
        let matches = catalog.filter { exercise in
            exercise.muscles.contains(muscle) && terms.allSatisfy { term in
                "\(exercise.name) \(exercise.equipment)".localizedStandardContains(term)
            }
        }
        // Put exercises focused on the selected muscle before compound movements
        // that also involve it, preserving the catalog's order within each group.
        return matches.filter { $0.muscles.first == muscle } + matches.filter { $0.muscles.first != muscle }
    }
}
