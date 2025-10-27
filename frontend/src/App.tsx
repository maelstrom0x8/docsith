import React from "react";
import { ThemeProvider, createTheme } from "@mui/material/styles";
import CssBaseline from "@mui/material/CssBaseline";
import { AppBar, Toolbar, Typography, Container, Box } from "@mui/material";
import DocumentUpload from "./components/DocumentUpload";
import DocumentSearch from "./components/DocumentSearch";
import NavigationTabs from "./components/NavigationTabs";


const theme = createTheme({
  palette: {
    mode: "light",
    primary: {
      main: "#6750A4",
      light: "#EADDFF",
      dark: "#21005D",
    },
    secondary: {
      main: "#625B71",
      light: "#E8DEF8",
      dark: "#1D192B",
    },
    background: {
      default: "#FFFBFE",
      paper: "#FFFBFE",
    },
  },
  typography: {
    fontFamily: "Roboto, sans-serif",
    h4: {
      fontWeight: 400,
      letterSpacing: "0.25px",
    },
    h6: {
      fontWeight: 500,
      letterSpacing: "0.15px",
    },
  },
  shape: {
    borderRadius: 12,
  },
  components: {
    MuiButton: {
      styleOverrides: {
        root: {
          borderRadius: 20,
          textTransform: "none",
          fontWeight: 500,
        },
      },
    },
    MuiCard: {
      styleOverrides: {
        root: {
          borderRadius: 12,
          boxShadow:
            "0px 1px 3px rgba(0, 0, 0, 0.12), 0px 1px 2px rgba(0, 0, 0, 0.24)",
        },
      },
    },
  },
});

function App() {
  const [currentTab, setCurrentTab] = React.useState(0);

  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <Box sx={{ flexGrow: 1 }}>
        <AppBar
          position="static"
          elevation={0}
          sx={{ bgcolor: "primary.main" }}
        >
          <Toolbar>
            <Typography
              variant="h6"
              component="div"
              sx={{ flexGrow: 1, fontWeight: 500 }}
            >
              Docsith
            </Typography>
            <Typography variant="body2" sx={{ opacity: 0.8 }}>
              Intelligent Document Processing
            </Typography>
          </Toolbar>
        </AppBar>

        <Container maxWidth="lg" sx={{ mt: 4, mb: 4 }}>
          <NavigationTabs currentTab={currentTab} onTabChange={setCurrentTab} />

          <Box sx={{ mt: 3 }}>
            {currentTab === 0 && <DocumentUpload />}
            {currentTab === 1 && <DocumentSearch />}
          </Box>
        </Container>
      </Box>
    </ThemeProvider>
  );
}

export default App;
