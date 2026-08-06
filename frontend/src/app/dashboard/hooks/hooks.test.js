import { act, renderHook } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { usePagination } from "./usePagination";
import { useUIState } from "./useUIState";
import { useRefs } from "./useRefs";

describe("usePagination", () => {
  it("starts on page 1 with one total page", () => {
    const { result } = renderHook(() => usePagination());
    expect(result.current.myPostsPage).toBe(1);
    expect(result.current.allPostsPage).toBe(1);
    expect(result.current.myPostsTotalPages).toBe(1);
    expect(result.current.allPostsTotalPages).toBe(1);
  });

  it("updates pages independently", () => {
    const { result } = renderHook(() => usePagination());
    act(() => {
      result.current.setMyPostsPage(3);
      result.current.setAllPostsPage(2);
      result.current.setMyPostsTotalPages(5);
      result.current.setAllPostsTotalPages(4);
    });
    expect(result.current.myPostsPage).toBe(3);
    expect(result.current.allPostsPage).toBe(2);
    expect(result.current.myPostsTotalPages).toBe(5);
    expect(result.current.allPostsTotalPages).toBe(4);
  });
});

describe("useUIState", () => {
  it("has sane defaults", () => {
    const { result } = renderHook(() => useUIState());
    expect(result.current.uploading).toBe(false);
    expect(result.current.uploadError).toBe("");
    expect(result.current.postData).toBe("");
    expect(result.current.postInput).toBe(false);
    expect(result.current.myPost).toBe(true);
    expect(result.current.selectedCategories).toEqual([]);
    expect(result.current.postImage).toBeNull();
  });

  it("updates individual fields", () => {
    const { result } = renderHook(() => useUIState());
    act(() => {
      result.current.setUploading(true);
      result.current.setUploadError("failed");
      result.current.setPostData("hello");
      result.current.setPostInput(true);
      result.current.setMyPost(false);
      result.current.setSelectedCategories([1, 2]);
      result.current.setPostImage("img");
      result.current.setUploadedUrl("http://img");
    });
    expect(result.current.uploading).toBe(true);
    expect(result.current.uploadError).toBe("failed");
    expect(result.current.postData).toBe("hello");
    expect(result.current.postInput).toBe(true);
    expect(result.current.myPost).toBe(false);
    expect(result.current.selectedCategories).toEqual([1, 2]);
    expect(result.current.postImage).toBe("img");
    expect(result.current.uploadedUrl).toBe("http://img");
  });
});

describe("useRefs", () => {
  it("exposes file and textarea refs", () => {
    const { result } = renderHook(() => useRefs());
    expect(result.current.fileInputRef.current).toBeNull();
    expect(result.current.textareaRef.current).toBeNull();
  });
});
