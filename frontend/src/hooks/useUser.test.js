import { act, renderHook, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { createElement } from "react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { useUser } from "./useUser";
import { fetchUser, logout } from "@/lib/api";

const { push } = vi.hoisted(() => ({ push: vi.fn() }));

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
}));

vi.mock("@/lib/api", () => ({
  fetchUser: vi.fn(),
  logout: vi.fn(),
}));

const makeWrapper = () => {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return ({ children }) =>
    createElement(QueryClientProvider, { client: queryClient }, children);
};

afterEach(() => {
  vi.clearAllMocks();
});

describe("useUser", () => {
  it("returns the current user from the user query", async () => {
    vi.mocked(fetchUser).mockResolvedValue({ userId: "u1", username: "alice" });
    const { result } = renderHook(() => useUser(), {
      wrapper: makeWrapper(),
    });

    await waitFor(() =>
      expect(result.current.user).toEqual({ userId: "u1", username: "alice" }),
    );
  });

  it("clears the session and redirects on logout", async () => {
    vi.mocked(fetchUser).mockResolvedValue({ userId: "u1" });
    vi.mocked(logout).mockResolvedValue(undefined);
    localStorage.setItem("token", "t");
    localStorage.setItem("user", "{}");

    const { result } = renderHook(() => useUser(), {
      wrapper: makeWrapper(),
    });

    await act(async () => {
      await result.current.handleLogout();
    });

    expect(logout).toHaveBeenCalled();
    expect(localStorage.getItem("token")).toBeNull();
    expect(localStorage.getItem("user")).toBeNull();
    expect(push).toHaveBeenCalledWith("/login");
  });

  it("clears the session even when the logout call fails", async () => {
    vi.mocked(fetchUser).mockResolvedValue({ userId: "u1" });
    vi.mocked(logout).mockRejectedValue(new Error("offline"));
    const error = vi.spyOn(console, "error").mockImplementation(() => {});
    localStorage.setItem("token", "t");

    const { result } = renderHook(() => useUser(), {
      wrapper: makeWrapper(),
    });

    await act(async () => {
      await result.current.handleLogout();
    });

    expect(error).toHaveBeenCalled();
    expect(localStorage.getItem("token")).toBeNull();
    expect(push).toHaveBeenCalledWith("/login");
    error.mockRestore();
  });
});
