# Simulations on spatial models

Status: design note, 2026-12-17. **Simulations are one of ModelGUI's aims (decided 2026-12-17).** The old simulation code is an unfinished prototype: phase 2 removes it, and a new simulation layer is designed after phase 4 ([plan](plan.md#features-under-consideration)).

## The aim
ModelGUI builds spatial models: surfaces, volumes, sections, point sets and graphs, with data attached to them. The original idea was to use those models as the basis for (bio)physical simulations, and to show the results on the models themselves. The idea still stands.

Other tools do this in their own fields, which shows it is worth doing:
- The Virtual Brain runs models of brain-region activity on a connectome, with delays from tract lengths, and neural fields on the cortical surface.
- SimNIBS computes the electric fields of brain stimulation in meshes of the head.
- NEURON simulates neurons with their real, branching shapes.

ModelGUI's strength is the spatial side: building, inspecting and editing the models, with attributes, pipelines, sections and videos. A simulation layer should build on that, not compete with these tools on their own ground.

## The old code
About 10,000 lines, written before the 2020 import into git.
- **A framework, in `mgui-core`** (`mgui.models`: 41 files, 2,900 lines). An engine steps a model through time. The model's components pass events to each other, each with a delay. An environment feeds inputs to the model and reads its outputs ("observables"). Updaters drive inputs, for example as pulse trains, and transfer functions (sigmoid, decay, hard limit) shape responses.
- **Neural models, in `mgui-neuro`** (`mgui.neuro`: 79 files, 7,000 lines):
  - simple neurons, built from somas, axons, dendrites and synapses that exchange events;
  - compartmental neurons, whose equations are solved with RK4;
  - cortical regions with a firing rate, joined by weighted, delayed connections, and loaded from a connectivity matrix or an XML file (`CorticalNetworkMatrixLoader`);
  - two artificial neural networks, a Kohonen map and a perceptron.
- **A run panel** (`InterfaceDynamicModelPanel`, 374 lines): choose a model, set the time step, and step, play or reset it.

**Its state (checked on 2026-12-17):**
- **The app can't reach it.** No init file loads the run panel, and 1.0.32's didn't either. The panel's "Add" button does nothing. The only way in is to load a cortical network, which adds the model and its graph to the workspace.
- **It can't run.** A network of three regions loads, but the first time step fails with a `NullPointerException`: the environment's input data source never creates its clock and signal values. So development stopped before a model ran.
- **Space plays no part in it.** Cortical regions have a location in 3D, but only to place the nodes of the network's graph. Delays are set per connection, not from distances, and nothing refers to meshes, volumes or sections.
- **Results can't be recorded or shown** as time series, plots or videos.

**Why it isn't revived:**
- It is unfinished and untested.
- Each component owns its solver. A coupled system, such as a network of regions, needs one solver for its whole state; stepping each part on its own, coupled only through events, is an approximation whose error nobody controls.
- Time steps are fixed, and events can run out of order, as a comment in the engine notes.
- The model classes are tied to the UI's (attributes, tree nodes, panels). Phases 3 and 4, which decouple the code and separate model from view, would have to carry all of it.

**What to keep from it** are its ideas, which this note records: a model of components stepped by an engine; an environment with named inputs and observables; connections with delays; a network loaded from a connectivity matrix, with regions placed in space and shown as a graph. The code stays in the git history.

## What a new design needs
- **Model state apart from the solver.** A model says how its state changes; a solver, chosen separately, advances the whole state. Commons Math 3, which `mgui-core` already uses, has ODE solvers: fixed-step ones such as `ClassicalRungeKuttaIntegrator`, adaptive ones such as `DormandPrince853Integrator`, and handlers for events and for each step. They would replace OSP's `RK4` too.
- **Delays.** Connections with conduction delays make *delay* differential equations, which Commons Math doesn't solve. Network simulators commonly use a fixed time step with a buffer of past states, and so can ModelGUI.
- **Space from ModelGUI's models.** The point of the layer. Examples:
  - on a surface mesh: neighbours, and the Laplace–Beltrami operator (cotangent weights) for diffusion or neural fields;
  - in a volume: the voxel grid, for finite differences;
  - between regions: distances in a straight line, along the surface, or along tracts, for delays;
  - regions from atlases and parcellations, as nodes of a network.
- **Results as data over time.** For each vertex, voxel, node or region, a time series. Stored as data attached to the model, results can be shown as colour maps on meshes, turned into videos with the existing video tasks, plotted with the planned plotting, and exported.
- **Parameters as attributes,** so the UI can edit them, sessions save them, and a run can be repeated: random numbers come from a recorded seed.
- **Runs off the UI's thread,** with progress and cancelling (`ProgressUpdater`), like other long tasks.
- **Tests with known answers.** For example, diffusion on a sphere: a pattern shaped like a spherical harmonic of degree *l* fades as e^(−*l*(*l*+1)*Dt*/*R*²). And characterisation tests, once a model's results are trusted ([concepts](concepts.md#pin-the-results-before-swapping-an-implementation)).
- **Model apart from view.** Simulation code with no Swing in it, and panels on top, registered by its module like other parts (phase 3).
- **Established simulators, through pipelines.** For heavy physics, such as finite-element fields or detailed neurons, ModelGUI can export the geometry, run the simulator as a pipeline process, and bring the results back onto the model.

## First targets (to choose from)
1. **Diffusion, or reaction–diffusion, on a cortical surface mesh.** Small, visual, and testable against the sphere's known answer. It needs the mesh operator, the solver, recorded results and a colour map over time: the whole path, end to end.
2. **A network of brain regions on a connectome,** with delays from distances. The successor to the old cortical networks: regions from a parcellation, connections from a matrix, activity shown on the surface and in the graph.
3. **A neural field on the cortical surface,** which combines the two: activity spreading over the mesh, with distance-dependent delays.

## When
After phase 4. The layer needs phase 3's registration of each module's parts, and phase 4's separation of model and view, and its results need the planned plotting and the colour maps. Until then, phases 3 and 4 should allow for it: models that step through time, and results that are data over time ([plan](plan.md#direction-draft-phases)).

## Open questions
- Which target comes first.
- What runs inside ModelGUI, and what goes to external simulators.
- How simulations and their results are saved: in sessions, or as files of their own.
- Units: ModelGUI's models carry no units today.
