const API_BASE_URL = "http://localhost:8082/api";

export interface Repository {
  id: string;
  name: string;
  description: string | null;
  visibility: "PRIVATE" | "PUBLIC";
  createdAt: string;
}

export interface CreateRepositoryRequest {
  name: string;
  description: string;
  visibility: "PRIVATE" | "PUBLIC";
}

export async function getRepositories(): Promise<Repository[]> {
  const response = await fetch(`${API_BASE_URL}/repositories`);

  if (!response.ok) {
    throw new Error("Failed to fetch repositories");
  }

  return response.json();
}

export async function createRepository(
  data: CreateRepositoryRequest
): Promise<Repository> {
  const response = await fetch(`${API_BASE_URL}/repositories`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(data),
  });

  if (!response.ok) {
    throw new Error("Failed to create repository");
  }

  return response.json();
}

