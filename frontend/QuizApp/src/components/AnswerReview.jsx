import React from "react";
import { Box, Card, Chip, Stack, Typography } from "@mui/material";
import CheckCircleIcon from "@mui/icons-material/CheckCircle";
import CancelIcon from "@mui/icons-material/Cancel";

/** Per-question review: [{ questionId, questionTitle, options, yourAnswer, rightAnswer, correct }]. */
function AnswerReview({ review }) {
  if (!review || review.length === 0) {
    return <Typography color="text.secondary">No review available for this attempt.</Typography>;
  }

  return (
    <Stack spacing={2} sx={{ textAlign: "left" }}>
      {review.map((item, index) => (
        <Card
          key={item.questionId}
          variant="outlined"
          sx={{ p: 2, borderLeft: `5px solid ${item.correct ? "#16a34a" : "#dc2626"}` }}
        >
          <Stack direction="row" spacing={1} alignItems="flex-start" justifyContent="space-between">
            <Typography fontWeight={600}>
              {index + 1}. {item.questionTitle}
            </Typography>
            {item.correct ? (
              <Chip icon={<CheckCircleIcon />} label="Correct" color="success" size="small" />
            ) : (
              <Chip icon={<CancelIcon />} label={item.yourAnswer ? "Wrong" : "Not answered"} color="error" size="small" />
            )}
          </Stack>

          <Box sx={{ mt: 1.5, ml: 1 }}>
            {item.options.map((opt, i) => {
              const isRight = opt === item.rightAnswer;
              const isYours = opt === item.yourAnswer;
              return (
                <Typography
                  key={i}
                  sx={{
                    py: 0.3,
                    px: 1,
                    borderRadius: 1,
                    fontWeight: isRight || isYours ? 600 : 400,
                    color: isRight ? "#15803d" : isYours ? "#b91c1c" : "inherit",
                    bgcolor: isRight ? "rgba(22,163,74,0.08)" : isYours ? "rgba(220,38,38,0.08)" : "transparent",
                  }}
                >
                  {String.fromCharCode(65 + i)}. {opt}
                  {isRight && "  ✓ right answer"}
                  {isYours && !isRight && "  ✗ your answer"}
                </Typography>
              );
            })}
          </Box>
        </Card>
      ))}
    </Stack>
  );
}

export default AnswerReview;
