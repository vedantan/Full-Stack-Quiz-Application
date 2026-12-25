import React from "react";
import { Box, Pagination, Typography } from "@mui/material";

/**
 * Pagination bar for a page object from the API: { page (0-based), totalPages, totalElements }.
 * onChange receives the new 0-based page number.
 */
function Pager({ page, onChange, label = "items" }) {
  if (!page || page.totalPages <= 1) {
    return page && page.totalElements > 0 ? (
      <Typography variant="body2" color="text.secondary" sx={{ mt: 2, textAlign: "center" }}>
        {page.totalElements} {label}
      </Typography>
    ) : null;
  }
  return (
    <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 1, mt: 3 }}>
      <Pagination
        count={page.totalPages}
        page={page.page + 1}
        onChange={(_, p) => onChange(p - 1)}
        color="primary"
        shape="rounded"
      />
      <Typography variant="body2" color="text.secondary">
        {page.totalElements} {label}
      </Typography>
    </Box>
  );
}

export default Pager;
