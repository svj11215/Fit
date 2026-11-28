import { useEffect, useRef, useState } from "react";
import {
  checkoutBranch,
  createBranch,
  createCommit,
  getBranches,
  getCommitDetails,
  getCommitFiles,
  getCommitHistory,
  getFileStatus,
  getRepositoryFiles,
  getStagedFiles,
  getWorkspace,
  initializeDefaultBranch,
  initializeWorkspace,
  stageFile,
  switchBranchPreservingStagedChanges,
  unstageFile,
  uploadRepositoryFile,
} from "../../services/api";
import type {
  BranchResponse,
  CommitDetailResponse,
  CommitFileResponse,
  CommitResponse,
  FileStatusResponse,
  RepositoryFile,
  StagingEntryResponse,
  WorkspaceResponse,
} from "../../types/fit";

interface RepositoryWorkspaceViewProps {
  repositoryId: string;
  repositoryName: string;
  onBack: () => void;
}

export default function RepositoryWorkspaceView({
  repositoryId,
  repositoryName,
  onBack,
}: RepositoryWorkspaceViewProps) {
  const [workspace, setWorkspace] = useState<WorkspaceResponse | null>(null);
  const [initializing, setInitializing] = useState(true);
  const [error, setError] = useState("");
  const [retryCount, setRetryCount] = useState(0);

  const [refreshing, setRefreshing] = useState(false);
  const [refreshError, setRefreshError] = useState("");

  const [branches, setBranches] = useState<BranchResponse[]>([]);
  const [branchesLoading, setBranchesLoading] = useState(false);
  const [branchesError, setBranchesError] = useState("");
  const [newBranchName, setNewBranchName] = useState("");
  const [creatingBranch, setCreatingBranch] = useState(false);
  const [branchCreateSuccess, setBranchCreateSuccess] = useState("");
  const [branchCreateError, setBranchCreateError] = useState("");
  const [switchingBranchId, setSwitchingBranchId] = useState<string | null>(null);
  const [switchingBranchMode, setSwitchingBranchMode] = useState<
    "checkout" | "switch" | null
  >(null);
  const [branchSwitchMessage, setBranchSwitchMessage] = useState("");
  const [branchSwitchError, setBranchSwitchError] = useState("");

  const [files, setFiles] = useState<RepositoryFile[]>([]);
  const [filesLoading, setFilesLoading] = useState(false);
  const [filesError, setFilesError] = useState("");

  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [uploadPath, setUploadPath] = useState("");
  const [uploading, setUploading] = useState(false);
  const [uploadError, setUploadError] = useState("");
  const [uploadSuccess, setUploadSuccess] = useState("");

  const [statuses, setStatuses] = useState<FileStatusResponse[]>([]);
  const [statusesLoading, setStatusesLoading] = useState(false);
  const [statusesError, setStatusesError] = useState("");

  const [staged, setStaged] = useState<StagingEntryResponse[]>([]);
  const [stagedLoading, setStagedLoading] = useState(false);
  const [stagedError, setStagedError] = useState("");
  const [stagingInProgress, setStagingInProgress] = useState<Set<string>>(
    new Set()
  );
  const [stagingMessage, setStagingMessage] = useState("");
  const [stagingError, setStagingError] = useState("");

  const [commitMessage, setCommitMessage] = useState("");
  const [committing, setCommitting] = useState(false);
  const [commitSuccess, setCommitSuccess] = useState("");
  const [commitError, setCommitError] = useState("");

  const [commits, setCommits] = useState<CommitResponse[]>([]);
  const [commitsLoading, setCommitsLoading] = useState(false);
  const [commitsError, setCommitsError] = useState("");

  const [selectedCommitId, setSelectedCommitId] = useState<string | null>(null);
  const [selectedCommitDetail, setSelectedCommitDetail] =
    useState<CommitDetailResponse | null>(null);
  const [selectedCommitFiles, setSelectedCommitFiles] = useState<
    CommitFileResponse[]
  >([]);
  const [commitDetailLoading, setCommitDetailLoading] = useState(false);
  const [commitDetailError, setCommitDetailError] = useState("");

  const isMountedRef = useRef(true);
  const refreshGenerationRef = useRef(0);
  const branchesGenerationRef = useRef(0);
  const filesGenerationRef = useRef(0);
  const statusesGenerationRef = useRef(0);
  const stagedGenerationRef = useRef(0);
  const commitsGenerationRef = useRef(0);
  const commitDetailGenerationRef = useRef(0);
  const repoSessionRef = useRef(0);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    isMountedRef.current = true;
    return () => {
      isMountedRef.current = false;
    };
  }, []);

  async function fetchFiles(targetRepositoryId: string) {
    const generation = ++filesGenerationRef.current;
    setFilesLoading(true);
    setFilesError("");

    try {
      const loadedFiles = await getRepositoryFiles(targetRepositoryId);
      if (!isMountedRef.current || filesGenerationRef.current !== generation) {
        return;
      }
      setFiles(loadedFiles);
    } catch (err) {
      if (!isMountedRef.current || filesGenerationRef.current !== generation) {
        return;
      }
      const message =
        err instanceof Error
          ? err.message
          : "Failed to load repository files.";
      setFilesError(message);
    } finally {
      if (isMountedRef.current && filesGenerationRef.current === generation) {
        setFilesLoading(false);
      }
    }
  }

  async function fetchStatuses(targetRepositoryId: string) {
    const generation = ++statusesGenerationRef.current;
    setStatusesLoading(true);
    setStatusesError("");

    try {
      const loadedStatuses = await getFileStatus(targetRepositoryId);
      if (!isMountedRef.current || statusesGenerationRef.current !== generation) {
        return;
      }
      setStatuses(loadedStatuses);
    } catch (err) {
      if (!isMountedRef.current || statusesGenerationRef.current !== generation) {
        return;
      }
      const message =
        err instanceof Error
          ? err.message
          : "Failed to load file statuses.";
      setStatusesError(message);
    } finally {
      if (isMountedRef.current && statusesGenerationRef.current === generation) {
        setStatusesLoading(false);
      }
    }
  }

  async function fetchStaged(targetRepositoryId: string) {
    const generation = ++stagedGenerationRef.current;
    setStagedLoading(true);
    setStagedError("");

    try {
      const loadedStaged = await getStagedFiles(targetRepositoryId);
      if (!isMountedRef.current || stagedGenerationRef.current !== generation) {
        return;
      }
      setStaged(loadedStaged);
    } catch (err) {
      if (!isMountedRef.current || stagedGenerationRef.current !== generation) {
        return;
      }
      const message =
        err instanceof Error ? err.message : "Failed to load staged files.";
      setStagedError(message);
    } finally {
      if (isMountedRef.current && stagedGenerationRef.current === generation) {
        setStagedLoading(false);
      }
    }
  }

  useEffect(() => {
    let cancelled = false;
    repoSessionRef.current += 1;
    refreshGenerationRef.current += 1;
    branchesGenerationRef.current += 1;
    filesGenerationRef.current += 1;
    statusesGenerationRef.current += 1;
    stagedGenerationRef.current += 1;
    setRefreshing(false);
    setRefreshError("");
    setBranches([]);
    setBranchesLoading(false);
    setBranchesError("");
    setNewBranchName("");
    setCreatingBranch(false);
    setBranchCreateSuccess("");
    setBranchCreateError("");
    setSwitchingBranchId(null);
    setSwitchingBranchMode(null);
    setBranchSwitchMessage("");
    setBranchSwitchError("");
    setFiles([]);
    setFilesLoading(false);
    setFilesError("");
    setSelectedFile(null);
    setUploadPath("");
    setUploading(false);
    setUploadError("");
    setUploadSuccess("");
    if (fileInputRef.current) {
      fileInputRef.current.value = "";
    }
    setStatuses([]);
    setStatusesLoading(false);
    setStatusesError("");
    setStaged([]);
    setStagedLoading(false);
    setStagedError("");
    setStagingInProgress(new Set());
    setStagingMessage("");
    setStagingError("");
    setCommitMessage("");
    setCommitting(false);
    setCommitSuccess("");
    setCommitError("");
    commitsGenerationRef.current += 1;
    commitDetailGenerationRef.current += 1;
    setCommits([]);
    setCommitsLoading(false);
    setCommitsError("");
    setSelectedCommitId(null);
    setSelectedCommitDetail(null);
    setSelectedCommitFiles([]);
    setCommitDetailLoading(false);
    setCommitDetailError("");

    async function initWorkspace() {
      setInitializing(true);
      setError("");
      setWorkspace(null);

      try {
        await initializeDefaultBranch(repositoryId);
        if (cancelled) return;

        await initializeWorkspace(repositoryId);
        if (cancelled) return;

        const loadedWorkspace = await getWorkspace(repositoryId);
        if (cancelled) return;

        setWorkspace(loadedWorkspace);
        setInitializing(false);
        fetchBranches(repositoryId);
        fetchFiles(repositoryId);
        fetchStatuses(repositoryId);
        fetchStaged(repositoryId);
        fetchCommitHistory(repositoryId);
      } catch (err) {
        if (cancelled) return;
        const message =
          err instanceof Error
            ? err.message
            : "Failed to initialize repository workspace.";
        setError(message);
        setWorkspace(null);
      } finally {
        if (!cancelled) {
          setInitializing(false);
        }
      }
    }

    initWorkspace();

    return () => {
      cancelled = true;
      repoSessionRef.current += 1;
      refreshGenerationRef.current += 1;
      branchesGenerationRef.current += 1;
      filesGenerationRef.current += 1;
      statusesGenerationRef.current += 1;
      stagedGenerationRef.current += 1;
      commitsGenerationRef.current += 1;
      commitDetailGenerationRef.current += 1;
    };
  }, [repositoryId, retryCount]);

  function handleRetry() {
    setRetryCount(count => count + 1);
  }

  async function handleRefresh() {
    if (initializing || refreshing) {
      return;
    }

    const generation = refreshGenerationRef.current;
    setRefreshing(true);
    setRefreshError("");

    try {
      const latestWorkspace = await getWorkspace(repositoryId);
      if (!isMountedRef.current || refreshGenerationRef.current !== generation) {
        return;
      }
      setWorkspace(latestWorkspace);
    } catch (err) {
      if (!isMountedRef.current || refreshGenerationRef.current !== generation) {
        return;
      }
      const message =
        err instanceof Error
          ? err.message
          : "Failed to refresh workspace branch information.";
      setRefreshError(message);
    } finally {
      if (isMountedRef.current && refreshGenerationRef.current === generation) {
        setRefreshing(false);
      }
    }
  }

  async function fetchBranches(targetRepositoryId: string) {
    const generation = ++branchesGenerationRef.current;
    setBranchesLoading(true);
    setBranchesError("");

    try {
      const loadedBranches = await getBranches(targetRepositoryId);
      if (
        !isMountedRef.current ||
        branchesGenerationRef.current !== generation
      ) {
        return;
      }
      setBranches(loadedBranches);
    } catch (err) {
      if (
        !isMountedRef.current ||
        branchesGenerationRef.current !== generation
      ) {
        return;
      }
      const message =
        err instanceof Error ? err.message : "Failed to load branches.";
      setBranchesError(message);
    } finally {
      if (
        isMountedRef.current &&
        branchesGenerationRef.current === generation
      ) {
        setBranchesLoading(false);
      }
    }
  }

  async function handleRefreshBranches() {
    if (initializing || !workspace || branchesLoading) {
      return;
    }
    await fetchBranches(repositoryId);
  }

  async function handleCheckout(branchId: string, branchName: string) {
    if (initializing || !workspace || switchingBranchId) {
      return;
    }

    if (
      !window.confirm(
        `Checkout branch "${branchName}"? This will replace your working files with the files from that branch.`
      )
    ) {
      return;
    }

    const session = repoSessionRef.current;
    setSwitchingBranchId(branchId);
    setSwitchingBranchMode("checkout");
    setBranchSwitchMessage("");
    setBranchSwitchError("");

    try {
      const result = await checkoutBranch(repositoryId, branchId);
      if (!isMountedRef.current || repoSessionRef.current !== session) return;

      let refreshedWorkspace: WorkspaceResponse;
      try {
        refreshedWorkspace = await getWorkspace(repositoryId);
      } catch (refreshErr) {
        if (!isMountedRef.current || repoSessionRef.current !== session) return;
        const refreshMessage =
          refreshErr instanceof Error
            ? refreshErr.message
            : "Failed to refresh active workspace.";
        setBranchSwitchError(
          `Checkout to "${result.activeBranchName}" may have succeeded, but refreshing the active workspace failed: ${refreshMessage}`
        );

        await Promise.all([
          fetchBranches(repositoryId),
          fetchFiles(repositoryId),
          fetchStatuses(repositoryId),
          fetchStaged(repositoryId),
          fetchCommitHistory(repositoryId),
        ]);
        return;
      }

      if (!isMountedRef.current || repoSessionRef.current !== session) return;

      setWorkspace(refreshedWorkspace);
      setBranchSwitchMessage(
        result.message ||
          `Checked out branch "${result.activeBranchName}" successfully. ${result.restoredFileCount} file(s) restored.`
      );

      await Promise.all([
        fetchBranches(repositoryId),
        fetchFiles(repositoryId),
        fetchStatuses(repositoryId),
        fetchStaged(repositoryId),
        fetchCommitHistory(repositoryId),
      ]);
    } catch (err) {
      if (!isMountedRef.current || repoSessionRef.current !== session) return;
      const message =
        err instanceof Error ? err.message : "Failed to checkout branch.";
      setBranchSwitchError(message);
    } finally {
      if (isMountedRef.current && repoSessionRef.current === session) {
        setSwitchingBranchId(null);
        setSwitchingBranchMode(null);
      }
    }
  }

  async function handleSwitchPreservingStaged(
    branchId: string,
    branchName: string
  ) {
    if (initializing || !workspace || switchingBranchId) {
      return;
    }

    if (
      !window.confirm(
        `Switch to branch "${branchName}" preserving staged changes? Your currently staged files will be carried over.`
      )
    ) {
      return;
    }

    const session = repoSessionRef.current;
    setSwitchingBranchId(branchId);
    setSwitchingBranchMode("switch");
    setBranchSwitchMessage("");
    setBranchSwitchError("");

    try {
      const updatedWorkspace = await switchBranchPreservingStagedChanges(
        repositoryId,
        branchId
      );
      if (!isMountedRef.current || repoSessionRef.current !== session) return;

      setWorkspace(updatedWorkspace);
      setBranchSwitchMessage(
        `Switched to branch "${updatedWorkspace.activeBranchName}" preserving staged changes.`
      );

      await Promise.all([
        fetchBranches(repositoryId),
        fetchFiles(repositoryId),
        fetchStatuses(repositoryId),
        fetchStaged(repositoryId),
        fetchCommitHistory(repositoryId),
      ]);
    } catch (err) {
      if (!isMountedRef.current || repoSessionRef.current !== session) return;
      const message =
        err instanceof Error
          ? err.message
          : "Failed to switch branch preserving staged changes.";
      setBranchSwitchError(message);
    } finally {
      if (isMountedRef.current && repoSessionRef.current === session) {
        setSwitchingBranchId(null);
        setSwitchingBranchMode(null);
      }
    }
  }

  async function handleCreateBranch(e: React.FormEvent) {
    e.preventDefault();
    const trimmedName = newBranchName.trim();
    if (
      creatingBranch ||
      switchingBranchId !== null ||
      initializing ||
      !workspace ||
      !trimmedName
    ) {
      return;
    }

    const session = repoSessionRef.current;
    setCreatingBranch(true);
    setBranchCreateSuccess("");
    setBranchCreateError("");

    try {
      const created = await createBranch(repositoryId, {
        name: trimmedName,
      });
      if (!isMountedRef.current || repoSessionRef.current !== session) {
        return;
      }

      setBranchCreateSuccess(`Branch "${created.name}" created successfully.`);
      setNewBranchName("");
      await fetchBranches(repositoryId);
    } catch (err) {
      if (!isMountedRef.current || repoSessionRef.current !== session) {
        return;
      }
      const message =
        err instanceof Error ? err.message : "Failed to create branch.";
      setBranchCreateError(message);
    } finally {
      if (isMountedRef.current && repoSessionRef.current === session) {
        setCreatingBranch(false);
      }
    }
  }

  async function handleRefreshFiles() {
    if (initializing || !workspace || filesLoading) {
      return;
    }
    await fetchFiles(repositoryId);
  }

  async function handleRefreshStatuses() {
    if (initializing || !workspace || statusesLoading) {
      return;
    }
    await fetchStatuses(repositoryId);
  }

  async function handleRefreshStaged() {
    if (initializing || !workspace || stagedLoading) {
      return;
    }
    await fetchStaged(repositoryId);
  }

  async function handleStageFile(filePath: string) {
    if (initializing || !workspace || stagingInProgress.has(filePath)) {
      return;
    }

    const session = repoSessionRef.current;
    setStagingInProgress(prev => new Set(prev).add(filePath));
    setStagingMessage("");
    setStagingError("");

    try {
      await stageFile(repositoryId, filePath);
      if (!isMountedRef.current || repoSessionRef.current !== session) return;

      setStagingMessage(`Staged "${filePath}" successfully.`);
      await fetchStaged(repositoryId);
    } catch (err) {
      if (!isMountedRef.current || repoSessionRef.current !== session) return;
      const message =
        err instanceof Error ? err.message : `Failed to stage "${filePath}".`;
      setStagingError(message);
    } finally {
      if (isMountedRef.current && repoSessionRef.current === session) {
        setStagingInProgress(prev => {
          const next = new Set(prev);
          next.delete(filePath);
          return next;
        });
      }
    }
  }

  async function handleUnstageFile(filePath: string) {
    if (initializing || !workspace || stagingInProgress.has(filePath)) {
      return;
    }

    const session = repoSessionRef.current;
    setStagingInProgress(prev => new Set(prev).add(filePath));
    setStagingMessage("");
    setStagingError("");

    try {
      await unstageFile(repositoryId, filePath);
      if (!isMountedRef.current || repoSessionRef.current !== session) return;

      setStagingMessage(`Unstaged "${filePath}" successfully.`);
      await fetchStaged(repositoryId);
    } catch (err) {
      if (!isMountedRef.current || repoSessionRef.current !== session) return;
      const message =
        err instanceof Error ? err.message : `Failed to unstage "${filePath}".`;
      setStagingError(message);
    } finally {
      if (isMountedRef.current && repoSessionRef.current === session) {
        setStagingInProgress(prev => {
          const next = new Set(prev);
          next.delete(filePath);
          return next;
        });
      }
    }
  }

  async function handleCommit(e: React.FormEvent) {
    e.preventDefault();
    const trimmedMessage = commitMessage.trim();
    if (
      committing ||
      initializing ||
      !workspace ||
      !trimmedMessage ||
      staged.length === 0
    ) {
      return;
    }

    const session = repoSessionRef.current;
    setCommitting(true);
    setCommitSuccess("");
    setCommitError("");

    try {
      const createdCommit = await createCommit(repositoryId, {
        message: trimmedMessage,
        branchId: workspace.activeBranchId,
      });
      if (!isMountedRef.current || repoSessionRef.current !== session) return;

      setCommitSuccess(`Commit created successfully (ID: ${createdCommit.id}).`);
      setCommitMessage("");

      await Promise.all([
        fetchStaged(repositoryId),
        fetchFiles(repositoryId),
        fetchStatuses(repositoryId),
        fetchCommitHistory(repositoryId),
        fetchBranches(repositoryId),
        handleRefresh(),
      ]);
    } catch (err) {
      if (!isMountedRef.current || repoSessionRef.current !== session) return;
      const message =
        err instanceof Error ? err.message : "Failed to create commit.";
      setCommitError(message);
    } finally {
      if (isMountedRef.current && repoSessionRef.current === session) {
        setCommitting(false);
      }
    }
  }

  async function fetchCommitHistory(targetRepositoryId: string) {
    const generation = ++commitsGenerationRef.current;
    setCommitsLoading(true);
    setCommitsError("");

    try {
      const loadedCommits = await getCommitHistory(targetRepositoryId);
      if (
        !isMountedRef.current ||
        commitsGenerationRef.current !== generation
      ) {
        return;
      }
      setCommits(loadedCommits);
    } catch (err) {
      if (
        !isMountedRef.current ||
        commitsGenerationRef.current !== generation
      ) {
        return;
      }
      const message =
        err instanceof Error ? err.message : "Failed to load commit history.";
      setCommitsError(message);
    } finally {
      if (isMountedRef.current && commitsGenerationRef.current === generation) {
        setCommitsLoading(false);
      }
    }
  }

  async function handleRefreshCommitHistory() {
    if (initializing || !workspace || commitsLoading) {
      return;
    }
    await fetchCommitHistory(repositoryId);
  }

  async function handleSelectCommit(commitId: string) {
    if (
      initializing ||
      !workspace ||
      (commitDetailLoading && selectedCommitId === commitId)
    ) {
      return;
    }

    const generation = ++commitDetailGenerationRef.current;
    setSelectedCommitId(commitId);
    setSelectedCommitDetail(null);
    setSelectedCommitFiles([]);
    setCommitDetailLoading(true);
    setCommitDetailError("");

    try {
      const [detail, commitFiles] = await Promise.all([
        getCommitDetails(repositoryId, commitId),
        getCommitFiles(repositoryId, commitId),
      ]);
      if (
        !isMountedRef.current ||
        commitDetailGenerationRef.current !== generation
      ) {
        return;
      }
      setSelectedCommitDetail(detail);
      setSelectedCommitFiles(commitFiles);
    } catch (err) {
      if (
        !isMountedRef.current ||
        commitDetailGenerationRef.current !== generation
      ) {
        return;
      }
      const message =
        err instanceof Error ? err.message : "Failed to load commit details.";
      setCommitDetailError(message);
    } finally {
      if (
        isMountedRef.current &&
        commitDetailGenerationRef.current === generation
      ) {
        setCommitDetailLoading(false);
      }
    }
  }

  function handleCloseCommitDetails() {
    commitDetailGenerationRef.current += 1;
    setSelectedCommitId(null);
    setSelectedCommitDetail(null);
    setSelectedCommitFiles([]);
    setCommitDetailLoading(false);
    setCommitDetailError("");
  }

  function handleFileSelected(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0] ?? null;
    setSelectedFile(file);
    setUploadError("");
    setUploadSuccess("");
    if (file) {
      setUploadPath(file.name);
    }
  }

  async function handleUpload() {
    if (uploading || !selectedFile || !uploadPath.trim()) {
      return;
    }

    const session = repoSessionRef.current;
    setUploading(true);
    setUploadError("");
    setUploadSuccess("");

    try {
      await uploadRepositoryFile(repositoryId, uploadPath.trim(), selectedFile);
      if (!isMountedRef.current || repoSessionRef.current !== session) return;

      setUploadSuccess(`Uploaded "${uploadPath.trim()}" successfully.`);
      setSelectedFile(null);
      setUploadPath("");

      // Reset the file input so the same file can be re-selected
      if (fileInputRef.current) {
        fileInputRef.current.value = "";
      }

      await fetchFiles(repositoryId);
      if (!isMountedRef.current || repoSessionRef.current !== session) return;
      await fetchStatuses(repositoryId);
    } catch (err) {
      if (!isMountedRef.current || repoSessionRef.current !== session) return;
      const message =
        err instanceof Error ? err.message : "File upload failed.";
      setUploadError(message);
    } finally {
      if (isMountedRef.current && repoSessionRef.current === session) {
        setUploading(false);
      }
    }
  }

  return (
    <div className="min-h-screen bg-slate-950 p-6 text-slate-100 md:p-10">
      <div className="mx-auto max-w-6xl space-y-6">
        <header className="flex flex-wrap items-start justify-between gap-4 border-b border-slate-800 pb-6">
          <div>
            <button
              type="button"
              onClick={onBack}
              className="mb-4 rounded-lg border border-slate-700 bg-slate-900 px-4 py-2 text-sm font-medium text-slate-200 transition hover:border-slate-500 hover:text-white"
            >
              ← Back to Repositories
            </button>

            <h1 className="break-words text-3xl font-bold text-white">
              {repositoryName}
            </h1>
            <p className="mt-1 font-mono text-xs text-slate-500">
              Repository ID: {repositoryId}
            </p>
          </div>
        </header>

        {initializing && (
          <div className="rounded-xl border border-slate-800 bg-slate-900 p-4 text-sm text-slate-300">
            Initializing repository workspace and default branch...
          </div>
        )}

        {!initializing && error && (
          <div className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-red-500/30 bg-red-500/10 p-4 text-sm text-red-300">
            <div>
              <p className="font-semibold text-red-200">
                Workspace initialization failed
              </p>
              <p className="mt-1">{error}</p>
            </div>
            <button
              type="button"
              onClick={handleRetry}
              className="rounded-lg bg-red-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-red-500"
            >
              Retry
            </button>
          </div>
        )}

        <section className="rounded-xl border border-slate-800 bg-slate-900 p-6">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="text-lg font-semibold text-white">Current Branch</h2>

            {workspace && !initializing && !error && (
              <button
                type="button"
                onClick={handleRefresh}
                disabled={refreshing}
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs font-medium text-slate-200 transition hover:border-slate-500 hover:text-white disabled:cursor-not-allowed disabled:opacity-50"
              >
                {refreshing ? "Refreshing..." : "Refresh"}
              </button>
            )}
          </div>

          {initializing ? (
            <p className="mt-2 text-sm text-slate-400">
              Loading active branch...
            </p>
          ) : error ? (
            <p className="mt-2 text-sm text-slate-400">
              Active branch unavailable until workspace initialization succeeds.
            </p>
          ) : workspace ? (
            <div className="mt-3 space-y-3">
              <div className="flex flex-wrap items-center gap-3 text-sm">
                <span className="rounded-full bg-blue-600/20 px-3 py-1 font-mono font-medium text-blue-300">
                  {workspace.activeBranchName}
                </span>
                <span className="font-mono text-xs text-slate-400">
                  Branch ID: {workspace.activeBranchId}
                </span>
              </div>

              {refreshError && (
                <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                  Refresh failed: {refreshError}
                </div>
              )}

              <div className="mt-4 space-y-4 border-t border-slate-800 pt-4">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <h3 className="text-sm font-semibold text-slate-200">
                    Repository Branches
                  </h3>
                  <button
                    type="button"
                    onClick={handleRefreshBranches}
                    disabled={branchesLoading}
                    className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs font-medium text-slate-200 transition hover:border-slate-500 hover:text-white disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    {branchesLoading ? "Refreshing..." : "Refresh Branches"}
                  </button>
                </div>

                <form
                  onSubmit={handleCreateBranch}
                  className="flex flex-wrap items-end gap-3 rounded-lg border border-slate-800 bg-slate-950 p-3"
                >
                  <div className="min-w-0 flex-1">
                    <label
                      htmlFor="new-branch-name-input"
                      className="mb-1 block text-xs text-slate-400"
                    >
                      New branch name
                    </label>
                    <input
                      id="new-branch-name-input"
                      type="text"
                      maxLength={255}
                      value={newBranchName}
                      onChange={e => setNewBranchName(e.target.value)}
                      placeholder="e.g. feature/login"
                      disabled={creatingBranch}
                      className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2 font-mono text-sm text-slate-100 outline-none placeholder:text-slate-500 focus:border-blue-500 disabled:opacity-50"
                    />
                  </div>
                  <button
                    type="submit"
                    disabled={
                      creatingBranch ||
                      switchingBranchId !== null ||
                      !newBranchName.trim()
                    }
                    className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-blue-500 disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    {creatingBranch ? "Creating..." : "Create Branch"}
                  </button>
                </form>

                {branchCreateSuccess && (
                  <div className="rounded-lg border border-green-500/30 bg-green-500/10 px-3 py-2 text-xs text-green-300">
                    {branchCreateSuccess}
                  </div>
                )}

                {branchCreateError && (
                  <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                    {branchCreateError}
                  </div>
                )}

                {branchSwitchMessage && (
                  <div className="rounded-lg border border-green-500/30 bg-green-500/10 px-3 py-2 text-xs text-green-300">
                    {branchSwitchMessage}
                  </div>
                )}

                {branchSwitchError && (
                  <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                    {branchSwitchError}
                  </div>
                )}

                {branchesError && (
                  <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                    {branchesError}
                  </div>
                )}

                {branchesLoading && (
                  <p className="text-sm text-slate-400">Loading branches...</p>
                )}

                {!branchesLoading && !branchesError && branches.length === 0 && (
                  <p className="text-sm text-slate-400">No branches found.</p>
                )}

                {branches.length > 0 && (
                  <ul className="divide-y divide-slate-800 rounded-lg border border-slate-800 bg-slate-950">
                    {branches.map(branch => {
                      const isActive = branch.id === workspace.activeBranchId;
                      return (
                        <li
                          key={branch.id}
                          className={`space-y-1 p-3 text-sm ${
                            isActive ? "bg-blue-950/30" : ""
                          }`}
                        >
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <span className="font-mono font-medium text-slate-100">
                              {branch.name}
                            </span>
                            <div className="flex flex-wrap items-center gap-2">
                              {isActive && (
                                <span className="rounded-full bg-blue-600/20 px-2.5 py-0.5 text-xs font-semibold text-blue-300">
                                  Active
                                </span>
                              )}
                              {branch.defaultBranch && (
                                <span className="rounded-full bg-slate-700/50 px-2.5 py-0.5 text-xs font-medium text-slate-300">
                                  Default
                                </span>
                              )}
                            </div>
                          </div>
                          <p className="break-all font-mono text-xs text-slate-500">
                            Branch ID: {branch.id}
                          </p>
                          <p className="break-all font-mono text-xs text-slate-500">
                            HEAD Commit: {branch.headCommitId ?? "No commits yet"}
                          </p>
                          {!isActive && (
                            <div className="flex flex-wrap gap-2 pt-1">
                              <button
                                type="button"
                                onClick={() =>
                                  handleCheckout(branch.id, branch.name)
                                }
                                disabled={!!switchingBranchId}
                                className="rounded-md bg-blue-600/20 px-2.5 py-1 text-xs font-medium text-blue-300 transition hover:bg-blue-600/40 disabled:cursor-not-allowed disabled:opacity-50"
                              >
                                {switchingBranchId === branch.id &&
                                switchingBranchMode === "checkout"
                                  ? "Checking out..."
                                  : "Checkout"}
                              </button>
                              <button
                                type="button"
                                onClick={() =>
                                  handleSwitchPreservingStaged(
                                    branch.id,
                                    branch.name
                                  )
                                }
                                disabled={!!switchingBranchId}
                                className="rounded-md bg-amber-600/20 px-2.5 py-1 text-xs font-medium text-amber-300 transition hover:bg-amber-600/40 disabled:cursor-not-allowed disabled:opacity-50"
                              >
                                {switchingBranchId === branch.id &&
                                switchingBranchMode === "switch"
                                  ? "Switching..."
                                  : "Switch Preserving Staged"}
                              </button>
                            </div>
                          )}
                        </li>
                      );
                    })}
                  </ul>
                )}
              </div>
            </div>
          ) : null}
        </section>

        <div className="grid gap-6 lg:grid-cols-2">
          <section className="rounded-xl border border-slate-800 bg-slate-900 p-6">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <h2 className="text-lg font-semibold text-white">
                Repository Files
              </h2>

              {workspace && !initializing && !error && (
                <button
                  type="button"
                  onClick={handleRefreshFiles}
                  disabled={filesLoading}
                  className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs font-medium text-slate-200 transition hover:border-slate-500 hover:text-white disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {filesLoading ? "Refreshing..." : "Refresh Files"}
                </button>
              )}
            </div>

            {initializing ? (
              <p className="mt-3 text-sm text-slate-400">
                Waiting for workspace initialization...
              </p>
            ) : error ? (
              <p className="mt-3 text-sm text-slate-400">
                Repository files unavailable until workspace initialization
                succeeds.
              </p>
            ) : (
              <div className="mt-3 space-y-4">
                <div className="space-y-3 rounded-lg border border-slate-700 bg-slate-950 p-4">
                  <p className="text-sm font-medium text-slate-200">
                    Upload a file
                  </p>

                  <input
                    id="file-upload-input"
                    ref={fileInputRef}
                    type="file"
                    onChange={handleFileSelected}
                    disabled={uploading}
                    className="block w-full text-sm text-slate-300 file:mr-3 file:rounded-md file:border-0 file:bg-slate-700 file:px-3 file:py-1.5 file:text-sm file:font-medium file:text-slate-200 hover:file:bg-slate-600 disabled:opacity-50"
                  />

                  <div className="flex flex-wrap items-end gap-3">
                    <div className="min-w-0 flex-1">
                      <label
                        htmlFor="upload-path-input"
                        className="mb-1 block text-xs text-slate-400"
                      >
                        Repository path
                      </label>
                      <input
                        id="upload-path-input"
                        type="text"
                        value={uploadPath}
                        onChange={e => setUploadPath(e.target.value)}
                        placeholder="e.g. src/Main.java"
                        disabled={uploading}
                        className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2 font-mono text-sm text-slate-100 outline-none placeholder:text-slate-500 focus:border-blue-500 disabled:opacity-50"
                      />
                    </div>

                    <button
                      type="button"
                      onClick={handleUpload}
                      disabled={uploading || !selectedFile || !uploadPath.trim()}
                      className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-blue-500 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                      {uploading ? "Uploading..." : "Upload"}
                    </button>
                  </div>

                  {uploadSuccess && (
                    <div className="rounded-lg border border-green-500/30 bg-green-500/10 px-3 py-2 text-xs text-green-300">
                      {uploadSuccess}
                    </div>
                  )}

                  {uploadError && (
                    <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                      {uploadError}
                    </div>
                  )}
                </div>

                <div className="space-y-3">
                  {filesError && (
                    <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                      {filesError}
                    </div>
                  )}

                  {filesLoading && (
                    <p className="text-sm text-slate-400">
                      Loading repository files...
                    </p>
                  )}

                  {!filesLoading && !filesError && files.length === 0 && (
                    <p className="text-sm text-slate-400">
                      No files in this repository yet.
                    </p>
                  )}

                  {files.length > 0 && (
                    <ul className="divide-y divide-slate-800 rounded-lg border border-slate-800 bg-slate-950">
                      {files.map(file => (
                        <li key={file.id} className="space-y-1 p-3 text-sm">
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <span className="break-all font-mono font-medium text-slate-100">
                              {file.filePath}
                            </span>
                            <span className="text-xs text-slate-400">
                              {file.fileSize} bytes
                            </span>
                          </div>
                          <p className="break-all font-mono text-xs text-slate-500">
                            Hash: {file.objectHash}
                          </p>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              </div>
            )}
          </section>

          <section className="rounded-xl border border-slate-800 bg-slate-900 p-6">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <h2 className="text-lg font-semibold text-white">File Status</h2>

              {workspace && !initializing && !error && (
                <button
                  type="button"
                  onClick={handleRefreshStatuses}
                  disabled={statusesLoading}
                  className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs font-medium text-slate-200 transition hover:border-slate-500 hover:text-white disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {statusesLoading ? "Refreshing..." : "Refresh Status"}
                </button>
              )}
            </div>

            {initializing ? (
              <p className="mt-3 text-sm text-slate-400">
                Waiting for workspace initialization...
              </p>
            ) : error ? (
              <p className="mt-3 text-sm text-slate-400">
                File status unavailable until workspace initialization succeeds.
              </p>
            ) : (
              <div className="mt-3 space-y-3">
                {statusesError && (
                  <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                    {statusesError}
                  </div>
                )}

                {statusesLoading && (
                  <p className="text-sm text-slate-400">
                    Loading file statuses...
                  </p>
                )}

                {!statusesLoading && !statusesError && statuses.length === 0 && (
                  <p className="text-sm text-slate-400">
                    No file status changes found.
                  </p>
                )}

                {statuses.length > 0 && (
                  <ul className="divide-y divide-slate-800 rounded-lg border border-slate-800 bg-slate-950">
                    {statuses.map(entry => (
                      <li key={entry.fileId} className="space-y-1 p-3 text-sm">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <span className="break-all font-mono font-medium text-slate-100">
                            {entry.filePath}
                          </span>
                          <div className="flex items-center gap-2">
                            <span
                              className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${entry.status === "ADDED"
                                ? "bg-green-600/20 text-green-300"
                                : entry.status === "MODIFIED"
                                  ? "bg-yellow-600/20 text-yellow-300"
                                  : "bg-slate-700/40 text-slate-400"
                                }`}
                            >
                              {entry.status}
                            </span>
                            {(entry.status === "ADDED" ||
                              entry.status === "MODIFIED") && (
                                <button
                                  type="button"
                                  onClick={() => handleStageFile(entry.filePath)}
                                  disabled={stagingInProgress.has(entry.filePath)}
                                  className="rounded-md bg-blue-600/20 px-2.5 py-0.5 text-xs font-medium text-blue-300 transition hover:bg-blue-600/40 disabled:cursor-not-allowed disabled:opacity-50"
                                >
                                  {stagingInProgress.has(entry.filePath)
                                    ? "Staging..."
                                    : "Stage"}
                                </button>
                              )}
                          </div>
                        </div>
                        <p className="break-all font-mono text-xs text-slate-500">
                          Current: {entry.currentHash}
                        </p>
                        <p className="break-all font-mono text-xs text-slate-500">
                          Committed: {entry.committedHash ?? "—"}
                        </p>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            )}
          </section>

          <section className="rounded-xl border border-slate-800 bg-slate-900 p-6">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <h2 className="text-lg font-semibold text-white">Staging Area</h2>

              {workspace && !initializing && !error && (
                <button
                  type="button"
                  onClick={handleRefreshStaged}
                  disabled={stagedLoading}
                  className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs font-medium text-slate-200 transition hover:border-slate-500 hover:text-white disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {stagedLoading ? "Refreshing..." : "Refresh Staging"}
                </button>
              )}
            </div>

            {initializing ? (
              <p className="mt-3 text-sm text-slate-400">
                Waiting for workspace initialization...
              </p>
            ) : error ? (
              <p className="mt-3 text-sm text-slate-400">
                Staging area unavailable until workspace initialization
                succeeds.
              </p>
            ) : (
              <div className="mt-3 space-y-3">
                {stagingMessage && (
                  <div className="rounded-lg border border-green-500/30 bg-green-500/10 px-3 py-2 text-xs text-green-300">
                    {stagingMessage}
                  </div>
                )}

                {stagingError && (
                  <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                    {stagingError}
                  </div>
                )}

                {stagedError && (
                  <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                    {stagedError}
                  </div>
                )}

                {stagedLoading && (
                  <p className="text-sm text-slate-400">
                    Loading staged files...
                  </p>
                )}

                {!stagedLoading && !stagedError && staged.length === 0 && (
                  <p className="text-sm text-slate-400">No files staged yet.</p>
                )}

                {staged.length > 0 && (
                  <ul className="divide-y divide-slate-800 rounded-lg border border-slate-800 bg-slate-950">
                    {staged.map(entry => (
                      <li key={entry.id} className="space-y-1 p-3 text-sm">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <span className="break-all font-mono font-medium text-slate-100">
                            {entry.filePath}
                          </span>
                          <button
                            type="button"
                            onClick={() => handleUnstageFile(entry.filePath)}
                            disabled={stagingInProgress.has(entry.filePath)}
                            className="rounded-md bg-red-600/20 px-2.5 py-0.5 text-xs font-medium text-red-300 transition hover:bg-red-600/40 disabled:cursor-not-allowed disabled:opacity-50"
                          >
                            {stagingInProgress.has(entry.filePath)
                              ? "Unstaging..."
                              : "Unstage"}
                          </button>
                        </div>
                        <p className="break-all font-mono text-xs text-slate-500">
                          Hash: {entry.objectHash}
                        </p>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            )}
          </section>

          <section className="rounded-xl border border-slate-800 bg-slate-900 p-6">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-lg font-semibold text-white">Commit</h2>
              {workspace && !initializing && !error && (
                <span className="rounded-full bg-slate-800 px-3 py-1 text-xs text-slate-300">
                  Staged files: {staged.length}
                </span>
              )}
            </div>

            {initializing ? (
              <p className="mt-3 text-sm text-slate-400">
                Waiting for workspace initialization...
              </p>
            ) : error || !workspace ? (
              <p className="mt-3 text-sm text-slate-400">
                Commit creation unavailable until workspace initialization
                succeeds.
              </p>
            ) : (
              <form onSubmit={handleCommit} className="mt-3 space-y-3">
                <div>
                  <label
                    htmlFor="commit-message-input"
                    className="mb-1 block text-xs text-slate-400"
                  >
                    Commit message
                  </label>
                  <textarea
                    id="commit-message-input"
                    rows={3}
                    maxLength={1000}
                    value={commitMessage}
                    onChange={e => setCommitMessage(e.target.value)}
                    placeholder="Describe your changes..."
                    disabled={committing}
                    className="w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-slate-100 outline-none placeholder:text-slate-500 focus:border-blue-500 disabled:opacity-50"
                  />
                </div>

                <div className="flex flex-wrap items-center justify-between gap-3">
                  <span className="text-xs text-slate-400">
                    Target branch:{" "}
                    <span className="font-mono text-slate-200">
                      {workspace.activeBranchName}
                    </span>
                  </span>

                  <button
                    type="submit"
                    disabled={
                      committing ||
                      initializing ||
                      !workspace ||
                      !commitMessage.trim() ||
                      staged.length === 0
                    }
                    className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-blue-500 disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    {committing ? "Committing..." : "Commit Changes"}
                  </button>
                </div>

                {commitSuccess && (
                  <div className="rounded-lg border border-green-500/30 bg-green-500/10 px-3 py-2 text-xs text-green-300">
                    {commitSuccess}
                  </div>
                )}

                {commitError && (
                  <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                    {commitError}
                  </div>
                )}
              </form>
            )}
          </section>
        </div>

        <section className="rounded-xl border border-slate-800 bg-slate-900 p-6">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="text-lg font-semibold text-white">Commit History</h2>

            {workspace && !initializing && !error && !selectedCommitId && (
              <button
                type="button"
                onClick={handleRefreshCommitHistory}
                disabled={commitsLoading}
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs font-medium text-slate-200 transition hover:border-slate-500 hover:text-white disabled:cursor-not-allowed disabled:opacity-50"
              >
                {commitsLoading ? "Refreshing..." : "Refresh History"}
              </button>
            )}

            {workspace && !initializing && !error && selectedCommitId && (
              <button
                type="button"
                onClick={handleCloseCommitDetails}
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs font-medium text-slate-200 transition hover:border-slate-500 hover:text-white"
              >
                ← Back to Commit History
              </button>
            )}
          </div>

          {initializing ? (
            <p className="mt-3 text-sm text-slate-400">
              Waiting for workspace initialization...
            </p>
          ) : error ? (
            <p className="mt-3 text-sm text-slate-400">
              Commit history unavailable until workspace initialization
              succeeds.
            </p>
          ) : selectedCommitId ? (
            <div className="mt-3 space-y-4">
              {commitDetailLoading && (
                <p className="text-sm text-slate-400">
                  Loading commit details...
                </p>
              )}

              {commitDetailError && (
                <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                  {commitDetailError}
                </div>
              )}

              {!commitDetailLoading &&
                !commitDetailError &&
                selectedCommitDetail && (
                  <div className="space-y-4 rounded-lg border border-slate-800 bg-slate-950 p-4">
                    <div className="space-y-1">
                      <p className="text-base font-semibold text-white">
                        {selectedCommitDetail.message}
                      </p>
                      <p className="break-all font-mono text-xs text-slate-400">
                        Commit ID: {selectedCommitDetail.id}
                      </p>
                      <div className="flex flex-wrap gap-4 text-xs text-slate-400">
                        <span>
                          Created:{" "}
                          {new Date(
                            selectedCommitDetail.createdAt
                          ).toLocaleString()}
                        </span>
                        <span>
                          Files changed: {selectedCommitDetail.filesChanged}
                        </span>
                      </div>
                    </div>

                    <div>
                      <h3 className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-400">
                        Commit Files ({selectedCommitFiles.length})
                      </h3>

                      {selectedCommitFiles.length === 0 ? (
                        <p className="text-sm text-slate-400">
                          No files recorded for this commit.
                        </p>
                      ) : (
                        <ul className="divide-y divide-slate-800 rounded-lg border border-slate-800 bg-slate-900">
                          {selectedCommitFiles.map(file => (
                            <li key={file.id} className="space-y-1 p-3 text-sm">
                              <p className="break-all font-mono font-medium text-slate-100">
                                {file.filePath}
                              </p>
                              <p className="break-all font-mono text-xs text-slate-500">
                                Hash: {file.objectHash}
                              </p>
                            </li>
                          ))}
                        </ul>
                      )}
                    </div>
                  </div>
                )}
            </div>
          ) : (
            <div className="mt-3 space-y-3">
              {commitsError && (
                <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">
                  {commitsError}
                </div>
              )}

              {commitsLoading && (
                <p className="text-sm text-slate-400">
                  Loading commit history...
                </p>
              )}

              {!commitsLoading && !commitsError && commits.length === 0 && (
                <p className="text-sm text-slate-400">No commits yet.</p>
              )}

              {commits.length > 0 && (
                <ul className="divide-y divide-slate-800 rounded-lg border border-slate-800 bg-slate-950">
                  {commits.map(commit => (
                    <li key={commit.id} className="space-y-2 p-4 text-sm">
                      <div className="flex flex-wrap items-start justify-between gap-3">
                        <div className="min-w-0 flex-1 space-y-1">
                          <p className="break-words font-medium text-white">
                            {commit.message}
                          </p>
                          <p className="break-all font-mono text-xs text-slate-500">
                            ID: {commit.id}
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={() => handleSelectCommit(commit.id)}
                          className="rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-xs font-medium text-slate-200 transition hover:border-slate-500 hover:text-white"
                        >
                          View Details
                        </button>
                      </div>
                      <div className="flex flex-wrap gap-4 text-xs text-slate-400">
                        <span>
                          Created: {new Date(commit.createdAt).toLocaleString()}
                        </span>
                        <span>Files changed: {commit.filesChanged}</span>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
