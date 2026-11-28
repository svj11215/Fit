import { useEffect, useState } from "react";
import RepositoryWorkspaceView from "./components/workspace/RepositoryWorkspaceView";
import {
  createRepository,
  getRepositories,
  type Repository,
} from "./services/api";

function App() {
  const [repositories, setRepositories] = useState<Repository[]>([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [error, setError] = useState("");
  const [selectedRepository, setSelectedRepository] = useState<{
    id: string;
    name: string;
  } | null>(null);
  const [activeNav, setActiveNav] = useState<"dashboard" | "repositories">(
    "dashboard"
  );

  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [visibility, setVisibility] = useState<"PRIVATE" | "PUBLIC">("PRIVATE");
  const [saving, setSaving] = useState(false);
  const [createError, setCreateError] = useState("");

  function openCreateModal() {
    setCreateError("");
    setShowModal(true);
  }

  async function loadRepositories() {
    try {
      setError("");
      const data = await getRepositories();
      setRepositories(data);
    } catch (err) {
      const message =
        err instanceof Error
          ? err.message
          : "Unable to load repositories. Check your backend.";
      setError(message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadRepositories();
  }, []);

  async function handleCreate(e: React.FormEvent) {
    e.preventDefault();

    if (saving || !name.trim()) return;

    try {
      setSaving(true);
      setCreateError("");

      await createRepository({
        name: name.trim(),
        description: description.trim(),
        visibility,
      });

      setName("");
      setDescription("");
      setVisibility("PRIVATE");
      setCreateError("");
      setShowModal(false);

      await loadRepositories();
    } catch (err) {
      const message =
        err instanceof Error
          ? err.message
          : "Repository creation failed. Please try again.";
      setCreateError(message);
    } finally {
      setSaving(false);
    }
  }

  if (selectedRepository) {
    return (
      <RepositoryWorkspaceView
        repositoryId={selectedRepository.id}
        repositoryName={selectedRepository.name}
        onBack={() => setSelectedRepository(null)}
      />
    );
  }

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <div className="flex min-h-screen">

        {/* Sidebar */}
        <aside className="hidden w-64 border-r border-slate-800 bg-slate-900 p-6 md:block">
          <h1 className="text-3xl font-bold tracking-tight text-white">
            FIT<span className="text-blue-500">.</span>
          </h1>
          <p className="mt-1 text-xs text-slate-500">
            Version Control Management
          </p>

          <nav className="mt-12 space-y-2" aria-label="Main navigation">
            <button
              type="button"
              onClick={() => {
                setActiveNav("dashboard");
                setSelectedRepository(null);
                setShowModal(false);
              }}
              className={`w-full rounded-lg px-4 py-3 text-left transition ${
                activeNav === "dashboard"
                  ? "bg-blue-600/15 font-medium text-blue-400"
                  : "text-slate-400 hover:bg-slate-800/60 hover:text-slate-200"
              }`}
            >
              ▦ &nbsp; Dashboard
            </button>
            <button
              type="button"
              onClick={() => {
                setActiveNav("repositories");
                setSelectedRepository(null);
                setShowModal(false);
              }}
              className={`w-full rounded-lg px-4 py-3 text-left transition ${
                activeNav === "repositories"
                  ? "bg-blue-600/15 font-medium text-blue-400"
                  : "text-slate-400 hover:bg-slate-800/60 hover:text-slate-200"
              }`}
            >
              ◫ &nbsp; Repositories
            </button>
          </nav>

          <div className="mt-12 border-t border-slate-800 pt-6 text-xs text-slate-500">
            FIT Version 1.0
            <br />
            Java-based VCS
          </div>
        </aside>

        {/* Main content */}
        <main className="flex-1 p-6 md:p-10">

          <header className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <p className="text-sm text-slate-500">Workspace / Overview</p>
              <h2 className="mt-2 text-3xl font-bold">Dashboard</h2>
              <p className="mt-2 text-slate-400">
                Manage your projects and track development.
              </p>
            </div>

            <button
              onClick={openCreateModal}
              className="rounded-lg bg-blue-600 px-5 py-3 font-medium text-white transition hover:bg-blue-500"
            >
              + New Repository
            </button>
          </header>

          {/* Statistics */}
          <section className="mt-10 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            <div className="rounded-xl border border-slate-800 bg-slate-900 p-6">
              <p className="text-sm text-slate-400">Total repositories</p>
              <h3 className="mt-3 text-4xl font-bold">
                {repositories.length}
              </h3>
            </div>

            <div className="rounded-xl border border-slate-800 bg-slate-900 p-6">
              <p className="text-sm text-slate-400">Private repositories</p>
              <h3 className="mt-3 text-4xl font-bold">
                {repositories.filter(r => r.visibility === "PRIVATE").length}
              </h3>
            </div>

            <div className="rounded-xl border border-slate-800 bg-slate-900 p-6">
              <p className="text-sm text-slate-400">Public repositories</p>
              <h3 className="mt-3 text-4xl font-bold">
                {repositories.filter(r => r.visibility === "PUBLIC").length}
              </h3>
            </div>
          </section>

          {/* Repository list */}
          <section className="mt-12">
            <div className="mb-6 flex items-center justify-between">
              <div>
                <h3 className="text-xl font-semibold">Your repositories</h3>
                <p className="mt-1 text-sm text-slate-500">
                  Your projects in FIT
                </p>
              </div>
            </div>

            {error && (
              <div className="mb-5 rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-sm text-red-400">
                {error}
              </div>
            )}

            {loading ? (
              <p className="text-slate-400">Loading repositories...</p>
            ) : repositories.length === 0 ? (
              <div className="rounded-xl border border-dashed border-slate-700 p-12 text-center">
                <div className="text-4xl">📁</div>
                <h4 className="mt-4 text-lg font-semibold">
                  No repositories yet
                </h4>
                <p className="mt-2 text-sm text-slate-500">
                  Create your first repository to get started.
                </p>
                <button
                  onClick={openCreateModal}
                  className="mt-5 rounded-lg bg-blue-600 px-5 py-2.5 text-sm font-medium"
                >
                  Create Repository
                </button>
              </div>
            ) : (
              <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
                {repositories.map(repo => (
                  <article
                    key={repo.id}
                    role="button"
                    tabIndex={0}
                    onClick={() =>
                      setSelectedRepository({ id: repo.id, name: repo.name })
                    }
                    onKeyDown={e => {
                      if (e.key === "Enter" || e.key === " ") {
                        e.preventDefault();
                        setSelectedRepository({ id: repo.id, name: repo.name });
                      }
                    }}
                    className="cursor-pointer rounded-xl border border-slate-800 bg-slate-900 p-6 transition hover:border-slate-600"
                  >
                    <div className="flex items-start justify-between">
                      <span className="text-2xl">📁</span>
                      <span className="rounded-full bg-slate-800 px-3 py-1 text-xs text-slate-400">
                        {repo.visibility}
                      </span>
                    </div>

                    <h4 className="mt-5 break-words text-lg font-semibold">
                      {repo.name}
                    </h4>

                    <p className="mt-2 min-h-10 text-sm text-slate-400">
                      {repo.description || "No description provided."}
                    </p>

                    <div className="mt-5 border-t border-slate-800 pt-4 text-xs text-slate-500">
                      Created:{" "}
                      {new Date(repo.createdAt).toLocaleDateString()}
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        </main>
      </div>

      {/* Create repository modal */}
      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4">
          <div className="w-full max-w-lg rounded-2xl border border-slate-700 bg-slate-900 p-7 shadow-2xl">
            <div className="flex items-center justify-between">
              <h3 className="text-xl font-bold">Create repository</h3>
              <button
                onClick={() => setShowModal(false)}
                className="text-xl text-slate-400 hover:text-white"
              >
                ×
              </button>
            </div>

            <p className="mt-2 text-sm text-slate-400">
              Create a new project repository in FIT.
            </p>

            {createError && (
              <div className="mt-4 rounded-lg border border-red-500/30 bg-red-500/10 p-3 text-sm text-red-400">
                {createError}
              </div>
            )}

            <form onSubmit={handleCreate} className="mt-6 space-y-5">
              <div>
                <label className="mb-2 block text-sm">Repository name</label>
                <input
                  required
                  maxLength={100}
                  value={name}
                  onChange={e => setName(e.target.value)}
                  placeholder="e.g. Student Management System"
                  className="w-full rounded-lg border border-slate-700 bg-slate-950 px-4 py-3 outline-none focus:border-blue-500"
                />
              </div>

              <div>
                <label className="mb-2 block text-sm">Description</label>
                <textarea
                  maxLength={500}
                  value={description}
                  onChange={e => setDescription(e.target.value)}
                  placeholder="Describe your project..."
                  rows={3}
                  className="w-full rounded-lg border border-slate-700 bg-slate-950 px-4 py-3 outline-none focus:border-blue-500"
                />
              </div>

              <div>
                <label className="mb-2 block text-sm">Visibility</label>
                <select
                  value={visibility}
                  onChange={e =>
                    setVisibility(e.target.value as "PRIVATE" | "PUBLIC")
                  }
                  className="w-full rounded-lg border border-slate-700 bg-slate-950 px-4 py-3 outline-none focus:border-blue-500"
                >
                  <option value="PRIVATE">Private</option>
                  <option value="PUBLIC">Public</option>
                </select>
              </div>

              <div className="flex justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => setShowModal(false)}
                  className="rounded-lg border border-slate-700 px-5 py-2.5 text-sm"
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-blue-600 px-5 py-2.5 text-sm font-medium disabled:opacity-50"
                >
                  {saving ? "Creating..." : "Create repository"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

export default App;
